package com.pharmacy.prescription.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class PrescriptionItemResponse {
    private Long id;
    private Long medicineId;
    private String medicineName;
    private String genericName;
    private String dosageForm;
    private String strength;
    private Integer quantityPrescribed;
    private Integer quantityDispensed;
    private Integer quantityRemaining;
    private boolean fullyDispensed;
    private String dosageInstructions;
    private Integer durationDays;
}
