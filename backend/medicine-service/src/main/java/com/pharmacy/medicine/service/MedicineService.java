package com.pharmacy.medicine.service;

import com.pharmacy.medicine.dto.request.CreateMedicineRequest;
import com.pharmacy.medicine.dto.request.UpdateMedicineRequest;
import com.pharmacy.medicine.dto.response.MedicineResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MedicineService {
    MedicineResponse create(CreateMedicineRequest request);
    MedicineResponse update(Long id, UpdateMedicineRequest request);
    MedicineResponse getById(Long id);
    Page<MedicineResponse> getAll(Pageable pageable);
    Page<MedicineResponse> search(String keyword, Pageable pageable);
    Page<MedicineResponse> getByCategory(String category, Pageable pageable);
    Page<MedicineResponse> getByPrescriptionRequired(boolean required, Pageable pageable);
    List<String> getAllCategories();
    void delete(Long id);
}
