package com.pharmacy.supplier.dto.response;

import lombok.Data;

import java.time.LocalDate;

@Data
public class InventoryItemResponse {
    private Long id;
    private Long medicineId;
    private String batchNumber;
    private Integer quantityInStock;
    private Integer reorderLevel;
    private LocalDate expiryDate;
}
