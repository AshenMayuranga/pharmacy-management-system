package com.pharmacy.inventory.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Produced to notification-service
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LowStockEvent {
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer currentStock;
    private Integer reorderLevel;
}
