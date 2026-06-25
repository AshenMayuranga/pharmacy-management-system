package com.pharmacy.prescription.repository;

import com.pharmacy.prescription.model.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {

    List<PrescriptionItem> findByPrescriptionId(Long prescriptionId);

    Optional<PrescriptionItem> findByPrescriptionIdAndMedicineId(Long prescriptionId, Long medicineId);
}
