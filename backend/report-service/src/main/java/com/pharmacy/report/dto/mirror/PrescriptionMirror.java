package com.pharmacy.report.dto.mirror;

import lombok.Data;

import java.time.LocalDate;

@Data
public class PrescriptionMirror {
    private Long id;
    private Long patientId;
    private String patientName;
    private String doctorName;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private String status;
}
