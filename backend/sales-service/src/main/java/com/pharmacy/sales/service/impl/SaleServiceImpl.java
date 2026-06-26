package com.pharmacy.sales.service.impl;

import com.pharmacy.sales.client.MedicineClient;
import com.pharmacy.sales.client.PatientClient;
import com.pharmacy.sales.client.PrescriptionClient;
import com.pharmacy.sales.dto.request.CreateSaleRequest;
import com.pharmacy.sales.dto.request.PrescriptionItemQuantityRequest;
import com.pharmacy.sales.dto.request.SaleItemRequest;
import com.pharmacy.sales.dto.request.UpdatePrescriptionQuantitiesRequest;
import com.pharmacy.sales.dto.response.*;
import com.pharmacy.sales.exception.ResourceNotFoundException;
import com.pharmacy.sales.exception.SaleException;
import com.pharmacy.sales.kafka.SaleEventProducer;
import com.pharmacy.sales.kafka.event.SaleCompletedEvent;
import com.pharmacy.sales.model.Sale;
import com.pharmacy.sales.model.SaleItem;
import com.pharmacy.sales.repository.SaleRepository;
import com.pharmacy.sales.service.SaleService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepository;
    private final MedicineClient medicineClient;
    private final PatientClient patientClient;
    private final PrescriptionClient prescriptionClient;
    private final SaleEventProducer saleEventProducer;

    @Override
    @Transactional
    public SaleResponse createSale(CreateSaleRequest request) {
        // Validate and fetch medicine details for each item
        List<SaleItem> saleItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        List<SaleCompletedEvent.SaleItemEvent> eventItems = new ArrayList<>();

        for (SaleItemRequest itemRequest : request.getItems()) {
            MedicineResponse medicine = fetchMedicine(itemRequest.getMedicineId());

            if (!medicine.isActive()) {
                throw new SaleException("Medicine '" + medicine.getName() + "' is no longer available");
            }

            BigDecimal unitPrice = medicine.getUnitPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            saleItems.add(SaleItem.builder()
                    .medicineId(itemRequest.getMedicineId())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(unitPrice)
                    .lineTotal(lineTotal)
                    .build());

            eventItems.add(SaleCompletedEvent.SaleItemEvent.builder()
                    .medicineId(itemRequest.getMedicineId())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(unitPrice)
                    .lineTotal(lineTotal)
                    .build());
        }

        BigDecimal discountPercent = request.getDiscountPercent() != null
                ? request.getDiscountPercent() : BigDecimal.ZERO;
        BigDecimal discountAmount = subtotal
                .multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.subtract(discountAmount);

        String invoiceNumber = generateInvoiceNumber();

        Sale sale = Sale.builder()
                .invoiceNumber(invoiceNumber)
                .patientId(request.getPatientId())
                .prescriptionId(request.getPrescriptionId())
                .cashierId(request.getCashierId())
                .subtotal(subtotal)
                .discountPercent(discountPercent)
                .discountAmount(discountAmount)
                .totalAmount(totalAmount)
                .paymentMethod(request.getPaymentMethod())
                .status(Sale.SaleStatus.COMPLETED)
                .notes(request.getNotes())
                .build();

        sale = saleRepository.save(sale);

        // Attach sale reference and persist items
        final Sale savedSale = sale;
        saleItems.forEach(item -> item.setSale(savedSale));
        sale.setItems(saleItems);
        sale = saleRepository.save(sale);

        // Publish Kafka event so inventory-service can deduct stock
        SaleCompletedEvent event = SaleCompletedEvent.builder()
                .saleId(sale.getId())
                .invoiceNumber(sale.getInvoiceNumber())
                .patientId(sale.getPatientId())
                .cashierId(sale.getCashierId())
                .totalAmount(sale.getTotalAmount())
                .completedAt(sale.getCreatedAt())
                .items(eventItems)
                .build();
        saleEventProducer.publishSaleCompleted(event);

        // If this sale is tied to a prescription, sync the dispensed quantities (best-effort)
        if (request.getPrescriptionId() != null) {
            try {
                List<PrescriptionItemQuantityRequest> prescriptionItems = request.getItems().stream()
                        .map(item -> PrescriptionItemQuantityRequest.builder()
                                .medicineId(item.getMedicineId())
                                .quantityToAdd(item.getQuantity())
                                .build())
                        .toList();
                prescriptionClient.updateDispensedQuantities(
                        request.getPrescriptionId(),
                        UpdatePrescriptionQuantitiesRequest.builder().items(prescriptionItems).build());
            } catch (Exception e) {
                log.warn("Failed to update prescription {} dispensed quantities after sale {}: {}",
                        request.getPrescriptionId(), sale.getInvoiceNumber(), e.getMessage());
            }
        }

        return toResponse(sale);
    }

    @Override
    public SaleResponse getSaleById(Long id) {
        return toResponse(findSale(id));
    }

    @Override
    public SaleResponse getSaleByInvoiceNumber(String invoiceNumber) {
        Sale sale = saleRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found: " + invoiceNumber));
        return toResponse(sale);
    }

    @Override
    public Page<SaleResponse> getAllSales(Pageable pageable) {
        return saleRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    public Page<SaleResponse> getSalesByPatient(Long patientId, Pageable pageable) {
        return saleRepository.findByPatientId(patientId, pageable).map(this::toResponse);
    }

    @Override
    public Page<SaleResponse> getSalesByCashier(Long cashierId, Pageable pageable) {
        return saleRepository.findByCashierId(cashierId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public SaleResponse voidSale(Long id, String reason) {
        Sale sale = findSale(id);
        if (sale.getStatus() == Sale.SaleStatus.VOIDED) {
            throw new SaleException("Sale " + sale.getInvoiceNumber() + " is already voided");
        }
        if (sale.getStatus() != Sale.SaleStatus.COMPLETED) {
            throw new SaleException("Only completed sales can be voided");
        }
        sale.setStatus(Sale.SaleStatus.VOIDED);
        sale.setNotes((sale.getNotes() != null ? sale.getNotes() + " | " : "") + "VOIDED: " + reason);
        return toResponse(saleRepository.save(sale));
    }

    @Override
    @Transactional
    public SaleResponse refundSale(Long id, String reason) {
        Sale sale = findSale(id);
        if (sale.getStatus() != Sale.SaleStatus.COMPLETED) {
            throw new SaleException("Only completed sales can be refunded. Current status: " + sale.getStatus());
        }
        sale.setStatus(Sale.SaleStatus.REFUNDED);
        sale.setNotes((sale.getNotes() != null ? sale.getNotes() + " | " : "") + "REFUNDED: " + reason);
        return toResponse(saleRepository.save(sale));
    }

    @Override
    public DailySummaryResponse getDailySummary(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end   = date.plusDays(1).atStartOfDay();

        List<Sale> sales = saleRepository.findByCreatedAtBetween(start, end);

        BigDecimal totalRevenue = sales.stream()
                .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
                .map(Sale::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDiscount = sales.stream()
                .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
                .map(Sale::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalTransactions = sales.stream()
                .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
                .count();

        Map<String, Long> txByMethod = sales.stream()
                .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
                .collect(Collectors.groupingBy(s -> s.getPaymentMethod().name(), Collectors.counting()));

        Map<String, BigDecimal> revenueByMethod = sales.stream()
                .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
                .collect(Collectors.groupingBy(
                        s -> s.getPaymentMethod().name(),
                        Collectors.reducing(BigDecimal.ZERO, Sale::getTotalAmount, BigDecimal::add)));

        return DailySummaryResponse.builder()
                .date(date)
                .totalTransactions(totalTransactions)
                .totalRevenue(totalRevenue)
                .totalDiscountGiven(totalDiscount)
                .transactionsByPaymentMethod(txByMethod)
                .revenueByPaymentMethod(revenueByMethod)
                .build();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Sale findSale(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + id));
    }

    private MedicineResponse fetchMedicine(Long medicineId) {
        try {
            return medicineClient.getMedicineById(medicineId);
        } catch (FeignException.NotFound e) {
            throw new SaleException("Medicine not found with id: " + medicineId);
        }
    }

    private String generateInvoiceNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uniquePart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String candidate = "INV-" + datePart + "-" + uniquePart;
        // Retry on the extremely rare UUID collision
        while (saleRepository.existsByInvoiceNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            candidate = "INV-" + datePart + "-" + uniquePart;
        }
        return candidate;
    }

    private SaleResponse toResponse(Sale sale) {
        // Optionally enrich with patient name (best-effort — skip if unavailable)
        String patientName = null;
        if (sale.getPatientId() != null) {
            try {
                patientName = patientClient.getPatientById(sale.getPatientId()).getFullName();
            } catch (Exception ignored) {
                // patient-service may be temporarily unavailable; return without name
            }
        }

        List<SaleItemResponse> items = sale.getItems() == null
                ? Collections.emptyList()
                : sale.getItems().stream().map(this::toItemResponse).toList();

        return SaleResponse.builder()
                .id(sale.getId())
                .invoiceNumber(sale.getInvoiceNumber())
                .patientId(sale.getPatientId())
                .patientName(patientName)
                .prescriptionId(sale.getPrescriptionId())
                .cashierId(sale.getCashierId())
                .subtotal(sale.getSubtotal())
                .discountPercent(sale.getDiscountPercent())
                .discountAmount(sale.getDiscountAmount())
                .totalAmount(sale.getTotalAmount())
                .paymentMethod(sale.getPaymentMethod())
                .status(sale.getStatus())
                .notes(sale.getNotes())
                .items(items)
                .createdAt(sale.getCreatedAt())
                .build();
    }

    private SaleItemResponse toItemResponse(SaleItem item) {
        // Enrich with medicine details best-effort
        String medicineName = null;
        String genericName  = null;
        String dosageForm   = null;
        String strength     = null;
        try {
            MedicineResponse med = medicineClient.getMedicineById(item.getMedicineId());
            medicineName = med.getName();
            genericName  = med.getGenericName();
            dosageForm   = med.getDosageForm();
            strength     = med.getStrength();
        } catch (Exception ignored) {}

        return SaleItemResponse.builder()
                .id(item.getId())
                .medicineId(item.getMedicineId())
                .medicineName(medicineName)
                .genericName(genericName)
                .dosageForm(dosageForm)
                .strength(strength)
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .lineTotal(item.getLineTotal())
                .build();
    }
}
