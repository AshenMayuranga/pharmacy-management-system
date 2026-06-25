package com.pharmacy.medicine.service.impl;

import com.pharmacy.medicine.dto.request.CreateMedicineRequest;
import com.pharmacy.medicine.dto.request.UpdateMedicineRequest;
import com.pharmacy.medicine.dto.response.MedicineResponse;
import com.pharmacy.medicine.exception.DuplicateResourceException;
import com.pharmacy.medicine.exception.ResourceNotFoundException;
import com.pharmacy.medicine.model.Medicine;
import com.pharmacy.medicine.repository.MedicineRepository;
import com.pharmacy.medicine.service.MedicineService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MedicineServiceImpl implements MedicineService {

    private final MedicineRepository medicineRepository;

    @Override
    @Transactional
    public MedicineResponse create(CreateMedicineRequest request) {
        if (medicineRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Medicine already exists: " + request.getName());
        }

        Medicine medicine = Medicine.builder()
                .name(request.getName())
                .genericName(request.getGenericName())
                .brand(request.getBrand())
                .category(request.getCategory())
                .dosageForm(request.getDosageForm())
                .strength(request.getStrength())
                .description(request.getDescription())
                .manufacturer(request.getManufacturer())
                .unitPrice(request.getUnitPrice())
                .requiresPrescription(request.isRequiresPrescription())
                .active(true)
                .build();

        return toResponse(medicineRepository.save(medicine));
    }

    @Override
    @Transactional
    public MedicineResponse update(Long id, UpdateMedicineRequest request) {
        Medicine medicine = findById(id);

        boolean nameChanged = !medicine.getName().equalsIgnoreCase(request.getName());
        if (nameChanged && medicineRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Medicine name already taken: " + request.getName());
        }

        medicine.setName(request.getName());
        medicine.setGenericName(request.getGenericName());
        medicine.setBrand(request.getBrand());
        medicine.setCategory(request.getCategory());
        medicine.setDosageForm(request.getDosageForm());
        medicine.setStrength(request.getStrength());
        medicine.setDescription(request.getDescription());
        medicine.setManufacturer(request.getManufacturer());
        medicine.setUnitPrice(request.getUnitPrice());
        medicine.setRequiresPrescription(request.isRequiresPrescription());

        return toResponse(medicineRepository.save(medicine));
    }

    @Override
    @Transactional(readOnly = true)
    public MedicineResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MedicineResponse> getAll(Pageable pageable) {
        return medicineRepository.findByActiveTrue(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MedicineResponse> search(String keyword, Pageable pageable) {
        return medicineRepository.search(keyword, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MedicineResponse> getByCategory(String category, Pageable pageable) {
        return medicineRepository.findByCategoryIgnoreCaseAndActiveTrue(category, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MedicineResponse> getByPrescriptionRequired(boolean required, Pageable pageable) {
        return medicineRepository.findByRequiresPrescriptionAndActiveTrue(required, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAllCategories() {
        return medicineRepository.findAllCategories();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Medicine medicine = findById(id);
        medicine.setActive(false);
        medicineRepository.save(medicine);
    }

    private Medicine findById(Long id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine not found with id: " + id));
    }

    private MedicineResponse toResponse(Medicine m) {
        return MedicineResponse.builder()
                .id(m.getId())
                .name(m.getName())
                .genericName(m.getGenericName())
                .brand(m.getBrand())
                .category(m.getCategory())
                .dosageForm(m.getDosageForm())
                .strength(m.getStrength())
                .description(m.getDescription())
                .manufacturer(m.getManufacturer())
                .unitPrice(m.getUnitPrice())
                .requiresPrescription(m.isRequiresPrescription())
                .active(m.isActive())
                .createdAt(m.getCreatedAt())
                .updatedAt(m.getUpdatedAt())
                .build();
    }
}
