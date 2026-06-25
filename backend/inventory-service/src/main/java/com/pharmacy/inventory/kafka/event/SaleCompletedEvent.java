package com.pharmacy.inventory.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

// Consumed from sales-service
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleCompletedEvent {
    private Long saleId;
    private List<SaleItem> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SaleItem {
        private Long medicineId;
        private Integer quantity;
    }
}
