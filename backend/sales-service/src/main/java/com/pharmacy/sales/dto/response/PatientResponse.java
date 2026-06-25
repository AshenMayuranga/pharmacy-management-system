package com.pharmacy.sales.dto.response;

import lombok.Data;

@Data
public class PatientResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String email;
    private String allergies;
}
