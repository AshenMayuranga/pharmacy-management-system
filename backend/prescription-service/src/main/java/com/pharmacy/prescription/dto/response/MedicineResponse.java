package com.pharmacy.prescription.dto.response;

import lombok.Getter;
import lombok.Setter;

// Mirror of medicine-service response used by Feign client
@Getter
@Setter
public class MedicineResponse {
    private Long id;
    private String name;
    private String genericName;
    private String dosageForm;
    private String strength;
    private boolean requiresPrescription;
}
