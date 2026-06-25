package com.pharmacy.sales.dto.response;

import com.pharmacy.sales.model.Sale;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class SaleResponse {
    private Long id;
    private String invoiceNumber;
    private Long patientId;
    private String patientName;
    private Long prescriptionId;
    private Long cashierId;
    private BigDecimal subtotal;
    private BigDecimal discountPercent;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private Sale.PaymentMethod paymentMethod;
    private Sale.SaleStatus status;
    private String notes;
    private List<SaleItemResponse> items;
    private LocalDateTime createdAt;
}
