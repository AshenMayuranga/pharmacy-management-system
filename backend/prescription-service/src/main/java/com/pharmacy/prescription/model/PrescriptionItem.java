package com.pharmacy.prescription.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "prescription_items")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @Column(nullable = false)
    private Long medicineId;

    @Column(nullable = false)
    private Integer quantityPrescribed;

    @Column(nullable = false)
    private Integer quantityDispensed;

    private String dosageInstructions;

    private Integer durationDays;
}
