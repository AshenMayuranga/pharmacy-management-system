package com.pharmacy.inventory.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

// Mirror of medicine-service response used by Feign client
@Getter
@Setter
public class MedicineResponse {
    private Long id;
    private String name;
    private String genericName;
    private String category;
    private String dosageForm;
    private String strength;
    private BigDecimal unitPrice;
    private boolean requiresPrescription;
}
