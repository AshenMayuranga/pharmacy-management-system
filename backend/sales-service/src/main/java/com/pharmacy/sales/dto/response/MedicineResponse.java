package com.pharmacy.sales.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MedicineResponse {
    private Long id;
    private String name;
    private String genericName;
    private String brand;
    private String category;
    private String dosageForm;
    private String strength;
    private BigDecimal unitPrice;
    private boolean requiresPrescription;
    private boolean active;
}
