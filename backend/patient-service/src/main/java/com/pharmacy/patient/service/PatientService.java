package com.pharmacy.patient.service;

import com.pharmacy.patient.dto.request.CreatePatientRequest;
import com.pharmacy.patient.dto.request.UpdatePatientRequest;
import com.pharmacy.patient.dto.response.PatientResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PatientService {
    PatientResponse create(CreatePatientRequest request);
    PatientResponse update(Long id, UpdatePatientRequest request);
    PatientResponse getById(Long id);
    PatientResponse getByPhone(String phone);
    Page<PatientResponse> getAll(Pageable pageable);
    Page<PatientResponse> search(String keyword, Pageable pageable);
    void delete(Long id);
}
