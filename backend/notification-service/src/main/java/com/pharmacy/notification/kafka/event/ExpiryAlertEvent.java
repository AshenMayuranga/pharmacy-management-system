package com.pharmacy.notification.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpiryAlertEvent {
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer quantityInStock;
    private LocalDate expiryDate;
    private Long daysUntilExpiry;
}
