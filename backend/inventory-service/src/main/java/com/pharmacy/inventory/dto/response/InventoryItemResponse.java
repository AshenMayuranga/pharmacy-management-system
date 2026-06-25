package com.pharmacy.inventory.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class InventoryItemResponse {
    private Long id;
    private Long medicineId;
    private String medicineName;
    private String medicineCategory;
    private String batchNumber;
    private Integer quantityInStock;
    private Integer reorderLevel;
    private boolean lowStock;
    private LocalDate expiryDate;
    private long daysUntilExpiry;
    private LocalDate manufactureDate;
    private Long supplierId;
    private LocalDateTime lastUpdated;
}
