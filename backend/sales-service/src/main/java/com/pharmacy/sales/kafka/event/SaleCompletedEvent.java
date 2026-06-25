package com.pharmacy.sales.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaleCompletedEvent {

    private Long saleId;
    private String invoiceNumber;
    private Long patientId;
    private Long cashierId;
    private BigDecimal totalAmount;
    private LocalDateTime completedAt;
    private List<SaleItemEvent> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SaleItemEvent {
        private Long medicineId;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
    }
}
