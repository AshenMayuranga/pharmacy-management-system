package com.pharmacy.supplier.dto.request;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class AddStockRequest {
    private Long medicineId;
    private String batchNumber;
    private Integer quantityToAdd;
    private Integer reorderLevel;
    private LocalDate expiryDate;
    private LocalDate manufactureDate;
    private Long supplierId;
}
