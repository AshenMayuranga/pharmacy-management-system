package com.pharmacy.sales.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SaleItemResponse {
    private Long id;
    private Long medicineId;
    private String medicineName;
    private String genericName;
    private String dosageForm;
    private String strength;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;
}
