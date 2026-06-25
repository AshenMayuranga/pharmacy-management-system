package com.pharmacy.prescription.dto.response;

import com.pharmacy.prescription.model.Prescription.PrescriptionStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
public class PrescriptionResponse {
    private Long id;
    private Long patientId;
    private String patientName;
    private String patientPhone;
    private String patientAllergies;
    private String doctorName;
    private String doctorLicense;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private boolean expired;
    private PrescriptionStatus status;
    private List<PrescriptionItemResponse> items;
    private String notes;
    private LocalDateTime createdAt;
}
