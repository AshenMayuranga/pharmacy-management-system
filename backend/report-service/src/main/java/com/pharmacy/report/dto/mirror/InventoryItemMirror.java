package com.pharmacy.report.dto.mirror;

import lombok.Data;

import java.time.LocalDate;

@Data
public class InventoryItemMirror {
    private Long id;
    private Long medicineId;
    private String medicineName;
    private String batchNumber;
    private Integer quantityInStock;
    private Integer reorderLevel;
    private LocalDate expiryDate;
    private Long daysUntilExpiry;
    private boolean lowStock;
}
