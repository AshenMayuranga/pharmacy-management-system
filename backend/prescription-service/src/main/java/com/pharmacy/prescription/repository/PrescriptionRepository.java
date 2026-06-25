package com.pharmacy.prescription.repository;

import com.pharmacy.prescription.model.Prescription;
import com.pharmacy.prescription.model.Prescription.PrescriptionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    Page<Prescription> findByPatientId(Long patientId, Pageable pageable);

    Page<Prescription> findByStatus(PrescriptionStatus status, Pageable pageable);

    Page<Prescription> findByPatientIdAndStatus(Long patientId, PrescriptionStatus status, Pageable pageable);

    // Prescriptions that have passed their expiry date and are still PENDING or PARTIALLY_DISPENSED
    @Query("""
            SELECT p FROM Prescription p
            WHERE p.expiryDate < :today
              AND p.status IN ('PENDING', 'PARTIALLY_DISPENSED')
            """)
    List<Prescription> findExpiredPrescriptions(@Param("today") LocalDate today);

    @Query("""
            SELECT p FROM Prescription p
            WHERE LOWER(p.doctorName) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR CAST(p.patientId AS string) LIKE CONCAT('%', :keyword, '%')
            """)
    Page<Prescription> search(@Param("keyword") String keyword, Pageable pageable);
}
