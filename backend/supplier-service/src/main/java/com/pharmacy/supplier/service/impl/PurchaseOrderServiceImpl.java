package com.pharmacy.supplier.service.impl;

import com.pharmacy.supplier.client.InventoryClient;
import com.pharmacy.supplier.client.MedicineClient;
import com.pharmacy.supplier.dto.request.*;
import com.pharmacy.supplier.dto.response.*;
import com.pharmacy.supplier.exception.ResourceNotFoundException;
import com.pharmacy.supplier.exception.SupplierException;
import com.pharmacy.supplier.model.PurchaseOrder;
import com.pharmacy.supplier.model.PurchaseOrderItem;
import com.pharmacy.supplier.model.Supplier;
import com.pharmacy.supplier.repository.PurchaseOrderRepository;
import com.pharmacy.supplier.repository.SupplierRepository;
import com.pharmacy.supplier.service.PurchaseOrderService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final MedicineClient medicineClient;
    private final InventoryClient inventoryClient;

    @Override
    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(CreatePurchaseOrderRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getSupplierId()));

        if (!supplier.isActive()) {
            throw new SupplierException("Supplier '" + supplier.getName() + "' is inactive");
        }

        List<PurchaseOrderItem> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (PurchaseOrderItemRequest itemReq : request.getItems()) {
            // Validate medicine exists
            try {
                medicineClient.getMedicineById(itemReq.getMedicineId());
            } catch (FeignException.NotFound e) {
                throw new SupplierException("Medicine not found with id: " + itemReq.getMedicineId());
            }

            BigDecimal lineTotal = itemReq.getUnitCost()
                    .multiply(BigDecimal.valueOf(itemReq.getQuantityOrdered()));
            totalAmount = totalAmount.add(lineTotal);

            items.add(PurchaseOrderItem.builder()
                    .medicineId(itemReq.getMedicineId())
                    .quantityOrdered(itemReq.getQuantityOrdered())
                    .unitCost(itemReq.getUnitCost())
                    .lineTotal(lineTotal)
                    .build());
        }

        PurchaseOrder order = PurchaseOrder.builder()
                .orderNumber(generateOrderNumber())
                .supplier(supplier)
                .status(PurchaseOrder.OrderStatus.PENDING)
                .totalAmount(totalAmount)
                .expectedDeliveryDate(request.getExpectedDeliveryDate())
                .notes(request.getNotes())
                .build();

        order = purchaseOrderRepository.save(order);

        final PurchaseOrder savedOrder = order;
        items.forEach(item -> item.setPurchaseOrder(savedOrder));
        order.setItems(items);
        order = purchaseOrderRepository.save(order);

        return toResponse(order);
    }

    @Override
    public PurchaseOrderResponse getPurchaseOrderById(Long id) {
        return toResponse(findOrder(id));
    }

    @Override
    public PurchaseOrderResponse getPurchaseOrderByOrderNumber(String orderNumber) {
        PurchaseOrder order = purchaseOrderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + orderNumber));
        return toResponse(order);
    }

    @Override
    public Page<PurchaseOrderResponse> getAllPurchaseOrders(Pageable pageable) {
        return purchaseOrderRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    public Page<PurchaseOrderResponse> getPurchaseOrdersBySupplier(Long supplierId, Pageable pageable) {
        return purchaseOrderRepository.findBySupplierId(supplierId, pageable).map(this::toResponse);
    }

    @Override
    public Page<PurchaseOrderResponse> getPurchaseOrdersByStatus(PurchaseOrder.OrderStatus status, Pageable pageable) {
        return purchaseOrderRepository.findByStatus(status, pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public PurchaseOrderResponse approvePurchaseOrder(Long id) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() != PurchaseOrder.OrderStatus.PENDING) {
            throw new SupplierException("Only PENDING orders can be approved. Current status: " + order.getStatus());
        }
        order.setStatus(PurchaseOrder.OrderStatus.APPROVED);
        return toResponse(purchaseOrderRepository.save(order));
    }

    @Override
    @Transactional
    public PurchaseOrderResponse receivePurchaseOrder(Long id, ReceivePurchaseOrderRequest request) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() != PurchaseOrder.OrderStatus.APPROVED) {
            throw new SupplierException("Only APPROVED orders can be received. Current status: " + order.getStatus());
        }

        // Map items by their id for quick lookup
        Map<Long, PurchaseOrderItem> itemMap = new HashMap<>();
        for (PurchaseOrderItem item : order.getItems()) {
            itemMap.put(item.getId(), item);
        }

        for (ReceiveItemRequest receiveItem : request.getItems()) {
            PurchaseOrderItem orderItem = itemMap.get(receiveItem.getPurchaseOrderItemId());
            if (orderItem == null) {
                throw new SupplierException("Purchase order item not found: " + receiveItem.getPurchaseOrderItemId());
            }
            if (receiveItem.getQuantityReceived() > orderItem.getQuantityOrdered()) {
                throw new SupplierException("Quantity received (" + receiveItem.getQuantityReceived()
                        + ") exceeds quantity ordered (" + orderItem.getQuantityOrdered() + ")");
            }

            orderItem.setQuantityReceived(receiveItem.getQuantityReceived());

            // Push stock into inventory-service
            AddStockRequest stockRequest = AddStockRequest.builder()
                    .medicineId(orderItem.getMedicineId())
                    .batchNumber(receiveItem.getBatchNumber())
                    .quantityToAdd(receiveItem.getQuantityReceived())
                    .reorderLevel(receiveItem.getReorderLevel() != null ? receiveItem.getReorderLevel() : 10)
                    .expiryDate(receiveItem.getExpiryDate())
                    .manufactureDate(receiveItem.getManufactureDate())
                    .supplierId(order.getSupplier().getId())
                    .build();

            try {
                inventoryClient.addStock(stockRequest);
            } catch (Exception e) {
                log.error("Failed to add stock for medicine {} batch {}: {}",
                        orderItem.getMedicineId(), receiveItem.getBatchNumber(), e.getMessage());
                throw new SupplierException("Failed to update inventory for medicine id: " + orderItem.getMedicineId()
                        + ". Please try again.");
            }
        }

        if (request.getNotes() != null) {
            order.setNotes((order.getNotes() != null ? order.getNotes() + " | " : "") + request.getNotes());
        }
        order.setStatus(PurchaseOrder.OrderStatus.RECEIVED);
        order.setReceivedDate(LocalDate.now());

        return toResponse(purchaseOrderRepository.save(order));
    }

    @Override
    @Transactional
    public PurchaseOrderResponse cancelPurchaseOrder(Long id, String reason) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() == PurchaseOrder.OrderStatus.RECEIVED) {
            throw new SupplierException("Cannot cancel an already received order");
        }
        if (order.getStatus() == PurchaseOrder.OrderStatus.CANCELLED) {
            throw new SupplierException("Order is already cancelled");
        }
        order.setStatus(PurchaseOrder.OrderStatus.CANCELLED);
        order.setNotes((order.getNotes() != null ? order.getNotes() + " | " : "") + "CANCELLED: " + reason);
        return toResponse(purchaseOrderRepository.save(order));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private PurchaseOrder findOrder(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found with id: " + id));
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uniquePart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String candidate = "PO-" + datePart + "-" + uniquePart;
        while (purchaseOrderRepository.existsByOrderNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            candidate = "PO-" + datePart + "-" + uniquePart;
        }
        return candidate;
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder order) {
        List<PurchaseOrderItemResponse> items = order.getItems() == null
                ? Collections.emptyList()
                : order.getItems().stream().map(this::toItemResponse).toList();

        return PurchaseOrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .supplierId(order.getSupplier().getId())
                .supplierName(order.getSupplier().getName())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .expectedDeliveryDate(order.getExpectedDeliveryDate())
                .receivedDate(order.getReceivedDate())
                .notes(order.getNotes())
                .items(items)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private PurchaseOrderItemResponse toItemResponse(PurchaseOrderItem item) {
        String medicineName = null;
        String genericName  = null;
        try {
            MedicineResponse med = medicineClient.getMedicineById(item.getMedicineId());
            medicineName = med.getName();
            genericName  = med.getGenericName();
        } catch (Exception ignored) {}

        return PurchaseOrderItemResponse.builder()
                .id(item.getId())
                .medicineId(item.getMedicineId())
                .medicineName(medicineName)
                .genericName(genericName)
                .quantityOrdered(item.getQuantityOrdered())
                .quantityReceived(item.getQuantityReceived())
                .unitCost(item.getUnitCost())
                .lineTotal(item.getLineTotal())
                .build();
    }
}
