package com.pharmacy.supplier.dto.response;

import com.pharmacy.supplier.model.PurchaseOrder;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class PurchaseOrderResponse {
    private Long id;
    private String orderNumber;
    private Long supplierId;
    private String supplierName;
    private PurchaseOrder.OrderStatus status;
    private BigDecimal totalAmount;
    private LocalDate expectedDeliveryDate;
    private LocalDate receivedDate;
    private String notes;
    private List<PurchaseOrderItemResponse> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
