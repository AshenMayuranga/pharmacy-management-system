package com.pharmacy.prescription.service;

import com.pharmacy.prescription.dto.request.CreatePrescriptionRequest;
import com.pharmacy.prescription.dto.request.DispensePrescriptionRequest;
import com.pharmacy.prescription.dto.request.UpdateQuantitiesRequest;
import com.pharmacy.prescription.dto.response.PrescriptionResponse;
import com.pharmacy.prescription.model.Prescription.PrescriptionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PrescriptionService {
    PrescriptionResponse create(CreatePrescriptionRequest request);
    PrescriptionResponse getById(Long id);
    Page<PrescriptionResponse> getAll(Pageable pageable);
    Page<PrescriptionResponse> getByPatient(Long patientId, Pageable pageable);
    Page<PrescriptionResponse> getByStatus(PrescriptionStatus status, Pageable pageable);
    Page<PrescriptionResponse> search(String keyword, Pageable pageable);
    PrescriptionResponse dispense(Long id, DispensePrescriptionRequest request);
    PrescriptionResponse updateDispensedQuantities(Long id, UpdateQuantitiesRequest request);
    PrescriptionResponse cancel(Long id);
    void expireOldPrescriptions();
}
