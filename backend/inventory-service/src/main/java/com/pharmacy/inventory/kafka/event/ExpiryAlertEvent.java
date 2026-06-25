package com.pharmacy.inventory.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// Produced to notification-service
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpiryAlertEvent {
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer quantityInStock;
    private LocalDate expiryDate;
    private long daysUntilExpiry;
}
