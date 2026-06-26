package com.pharmacy.inventory.service.impl;

import com.pharmacy.inventory.client.MedicineClient;
import com.pharmacy.inventory.dto.request.AddStockRequest;
import com.pharmacy.inventory.dto.request.StockAdjustmentRequest;
import com.pharmacy.inventory.dto.response.InventoryItemResponse;
import com.pharmacy.inventory.dto.response.InventoryTransactionResponse;
import com.pharmacy.inventory.dto.response.MedicineResponse;
import com.pharmacy.inventory.exception.InsufficientStockException;
import com.pharmacy.inventory.exception.ResourceNotFoundException;
import com.pharmacy.inventory.kafka.InventoryEventProducer;
import com.pharmacy.inventory.kafka.event.ExpiryAlertEvent;
import com.pharmacy.inventory.kafka.event.LowStockEvent;
import com.pharmacy.inventory.model.InventoryItem;
import com.pharmacy.inventory.model.InventoryTransaction;
import com.pharmacy.inventory.model.InventoryTransaction.TransactionType;
import com.pharmacy.inventory.repository.InventoryRepository;
import com.pharmacy.inventory.repository.InventoryTransactionRepository;
import com.pharmacy.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final InventoryEventProducer eventProducer;
    private final MedicineClient medicineClient;

    @Value("${inventory.expiry-alert-days:30}")
    private int expiryAlertDays;

    @Override
    @Transactional
    public InventoryItemResponse addStock(AddStockRequest request) {
        if (inventoryRepository.existsByBatchNumber(request.getBatchNumber())) {
            throw new IllegalArgumentException("Batch number already exists: " + request.getBatchNumber());
        }

        MedicineResponse medicine = medicineClient.getMedicineById(request.getMedicineId());

        InventoryItem item = InventoryItem.builder()
                .medicineId(request.getMedicineId())
                .batchNumber(request.getBatchNumber())
                .quantityInStock(request.getQuantity())
                .reorderLevel(request.getReorderLevel())
                .expiryDate(request.getExpiryDate())
                .manufactureDate(request.getManufactureDate())
                .supplierId(request.getSupplierId())
                .build();

        InventoryItem saved = inventoryRepository.save(item);
        recordTransaction(saved, TransactionType.STOCK_IN, request.getQuantity(), "New stock received", null);

        return toResponse(saved, medicine);
    }

    @Override
    @Transactional
    public InventoryItemResponse adjustStock(Long id, StockAdjustmentRequest request) {
        InventoryItem item = findById(id);
        MedicineResponse medicine = medicineClient.getMedicineById(item.getMedicineId());

        int newQuantity = switch (request.getType()) {
            case STOCK_IN -> item.getQuantityInStock() + request.getQuantity();
            case STOCK_OUT -> {
                if (item.getQuantityInStock() < request.getQuantity()) {
                    throw new InsufficientStockException(
                            "Not enough stock. Available: " + item.getQuantityInStock());
                }
                yield item.getQuantityInStock() - request.getQuantity();
            }
            case ADJUSTMENT -> request.getQuantity();
        };

        item.setQuantityInStock(newQuantity);
        InventoryItem saved = inventoryRepository.save(item);
        recordTransaction(saved, request.getType(), request.getQuantity(), request.getReason(), null);

        if (saved.getQuantityInStock() <= saved.getReorderLevel()) {
            eventProducer.sendLowStockAlert(LowStockEvent.builder()
                    .medicineId(saved.getMedicineId())
                    .medicineName(medicine.getName())
                    .batchNumber(saved.getBatchNumber())
                    .currentStock(saved.getQuantityInStock())
                    .reorderLevel(saved.getReorderLevel())
                    .build());
        }

        return toResponse(saved, medicine);
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryItemResponse getById(Long id) {
        InventoryItem item = findById(id);
        MedicineResponse medicine = medicineClient.getMedicineById(item.getMedicineId());
        return toResponse(item, medicine);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> getAll(Pageable pageable) {
        return inventoryRepository.findAll(pageable)
                .map(item -> toResponse(item, medicineClient.getMedicineById(item.getMedicineId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryItemResponse> getByMedicineId(Long medicineId) {
        MedicineResponse medicine = medicineClient.getMedicineById(medicineId);
        return inventoryRepository.findByMedicineId(medicineId)
                .stream()
                .map(item -> toResponse(item, medicine))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> getLowStockItems(Pageable pageable) {
        return inventoryRepository.findLowStockItems(pageable)
                .map(item -> toResponse(item, medicineClient.getMedicineById(item.getMedicineId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> getExpiringItems(int withinDays, Pageable pageable) {
        LocalDate threshold = LocalDate.now().plusDays(withinDays);
        return inventoryRepository.findExpiringItems(threshold, pageable)
                .map(item -> toResponse(item, medicineClient.getMedicineById(item.getMedicineId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryTransactionResponse> getTransactionsByMedicine(Long medicineId, Pageable pageable) {
        return transactionRepository.findByMedicineIdOrderByCreatedAtDesc(medicineId, pageable)
                .map(this::toTransactionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Integer getTotalStock(Long medicineId) {
        return inventoryRepository.getTotalStockByMedicineId(medicineId);
    }

    @Override
    @Transactional
    public void deductStockForSale(Long medicineId, Integer quantity, Long saleId) {
        List<InventoryItem> batches = inventoryRepository
                .findAvailableBatchesByMedicineId(medicineId, LocalDate.now());

        int remaining = quantity;
        for (InventoryItem batch : batches) {
            if (remaining <= 0) break;

            int deduct = Math.min(batch.getQuantityInStock(), remaining);
            batch.setQuantityInStock(batch.getQuantityInStock() - deduct);
            remaining -= deduct;

            InventoryItem saved = inventoryRepository.save(batch);
            recordTransaction(saved, TransactionType.STOCK_OUT, deduct, "Sale deduction", saleId);

            if (saved.getQuantityInStock() <= saved.getReorderLevel()) {
                MedicineResponse medicine = medicineClient.getMedicineById(medicineId);
                eventProducer.sendLowStockAlert(LowStockEvent.builder()
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(saved.getBatchNumber())
                        .currentStock(saved.getQuantityInStock())
                        .reorderLevel(saved.getReorderLevel())
                        .build());
            }
        }

        if (remaining > 0) {
            log.warn("Could not fully deduct stock for medicine {}. Remaining shortfall: {}", medicineId, remaining);
        }
    }

    @Override
    @Transactional
    public void deductStockForPrescription(Long medicineId, Integer quantity, Long prescriptionId) {
        List<InventoryItem> batches = inventoryRepository
                .findAvailableBatchesByMedicineId(medicineId, LocalDate.now());

        int remaining = quantity;
        for (InventoryItem batch : batches) {
            if (remaining <= 0) break;

            int deduct = Math.min(batch.getQuantityInStock(), remaining);
            batch.setQuantityInStock(batch.getQuantityInStock() - deduct);
            remaining -= deduct;

            InventoryItem saved = inventoryRepository.save(batch);
            recordTransaction(saved, TransactionType.STOCK_OUT, deduct, "Prescription dispense", prescriptionId);

            if (saved.getQuantityInStock() <= saved.getReorderLevel()) {
                MedicineResponse medicine = medicineClient.getMedicineById(medicineId);
                eventProducer.sendLowStockAlert(LowStockEvent.builder()
                        .medicineId(medicineId)
                        .medicineName(medicine.getName())
                        .batchNumber(saved.getBatchNumber())
                        .currentStock(saved.getQuantityInStock())
                        .reorderLevel(saved.getReorderLevel())
                        .build());
            }
        }

        if (remaining > 0) {
            log.warn("Could not fully deduct stock for medicine {} (prescription {}). Shortfall: {}",
                    medicineId, prescriptionId, remaining);
        }
    }

    @Override
    public void checkAndPublishAlerts() {
        LocalDate expiryThreshold = LocalDate.now().plusDays(expiryAlertDays);

        inventoryRepository.findLowStockItems().forEach(item -> {
            try {
                MedicineResponse medicine = medicineClient.getMedicineById(item.getMedicineId());
                eventProducer.sendLowStockAlert(LowStockEvent.builder()
                        .medicineId(item.getMedicineId())
                        .medicineName(medicine.getName())
                        .batchNumber(item.getBatchNumber())
                        .currentStock(item.getQuantityInStock())
                        .reorderLevel(item.getReorderLevel())
                        .build());
            } catch (Exception e) {
                log.error("Failed to send low-stock alert for item {}: {}", item.getId(), e.getMessage());
            }
        });

        inventoryRepository.findExpiringItems(expiryThreshold).forEach(item -> {
            try {
                MedicineResponse medicine = medicineClient.getMedicineById(item.getMedicineId());
                long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), item.getExpiryDate());
                eventProducer.sendExpiryAlert(ExpiryAlertEvent.builder()
                        .medicineId(item.getMedicineId())
                        .medicineName(medicine.getName())
                        .batchNumber(item.getBatchNumber())
                        .quantityInStock(item.getQuantityInStock())
                        .expiryDate(item.getExpiryDate())
                        .daysUntilExpiry(daysLeft)
                        .build());
            } catch (Exception e) {
                log.error("Failed to send expiry alert for item {}: {}", item.getId(), e.getMessage());
            }
        });
    }

    private InventoryItem findById(Long id) {
        return inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with id: " + id));
    }

    private void recordTransaction(InventoryItem item, TransactionType type,
                                   Integer quantity, String reason, Long referenceId) {
        transactionRepository.save(InventoryTransaction.builder()
                .inventoryItemId(item.getId())
                .medicineId(item.getMedicineId())
                .type(type)
                .quantity(quantity)
                .reason(reason)
                .referenceId(referenceId)
                .build());
    }

    private InventoryItemResponse toResponse(InventoryItem item, MedicineResponse medicine) {
        long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDate.now(), item.getExpiryDate());
        return InventoryItemResponse.builder()
                .id(item.getId())
                .medicineId(item.getMedicineId())
                .medicineName(medicine != null ? medicine.getName() : "Unknown")
                .medicineCategory(medicine != null ? medicine.getCategory() : "Unknown")
                .batchNumber(item.getBatchNumber())
                .quantityInStock(item.getQuantityInStock())
                .reorderLevel(item.getReorderLevel())
                .lowStock(item.getQuantityInStock() <= item.getReorderLevel())
                .expiryDate(item.getExpiryDate())
                .daysUntilExpiry(daysUntilExpiry)
                .manufactureDate(item.getManufactureDate())
                .supplierId(item.getSupplierId())
                .lastUpdated(item.getLastUpdated())
                .build();
    }

    private InventoryTransactionResponse toTransactionResponse(InventoryTransaction t) {
        return InventoryTransactionResponse.builder()
                .id(t.getId())
                .inventoryItemId(t.getInventoryItemId())
                .medicineId(t.getMedicineId())
                .type(t.getType())
                .quantity(t.getQuantity())
                .reason(t.getReason())
                .referenceId(t.getReferenceId())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
