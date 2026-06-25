package com.pharmacy.medicine.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class MedicineResponse {
    private Long id;
    private String name;
    private String genericName;
    private String brand;
    private String category;
    private String dosageForm;
    private String strength;
    private String description;
    private String manufacturer;
    private BigDecimal unitPrice;
    private boolean requiresPrescription;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
