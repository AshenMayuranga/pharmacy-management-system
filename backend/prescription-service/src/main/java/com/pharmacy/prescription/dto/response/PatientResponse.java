package com.pharmacy.prescription.dto.response;

import lombok.Getter;
import lombok.Setter;

// Mirror of patient-service response used by Feign client
@Getter
@Setter
public class PatientResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String allergies;
}
