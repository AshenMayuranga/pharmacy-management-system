package com.pharmacy.notification.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LowStockEvent {
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer currentStock;
    private Integer reorderLevel;
}
