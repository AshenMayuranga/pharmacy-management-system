package com.pharmacy.patient.repository;

import com.pharmacy.patient.model.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByPhone(String phone);

    Optional<Patient> findByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    @Query("""
            SELECT p FROM Patient p
            WHERE LOWER(p.firstName) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(p.lastName)  LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR p.phone            LIKE CONCAT('%', :keyword, '%')
               OR LOWER(p.email)     LIKE LOWER(CONCAT('%', :keyword, '%'))
            """)
    Page<Patient> search(@Param("keyword") String keyword, Pageable pageable);
}
