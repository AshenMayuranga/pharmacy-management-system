package com.pharmacy.supplier.service.impl;

import com.pharmacy.supplier.dto.request.CreateSupplierRequest;
import com.pharmacy.supplier.dto.request.UpdateSupplierRequest;
import com.pharmacy.supplier.dto.response.SupplierResponse;
import com.pharmacy.supplier.exception.DuplicateResourceException;
import com.pharmacy.supplier.exception.ResourceNotFoundException;
import com.pharmacy.supplier.model.Supplier;
import com.pharmacy.supplier.repository.SupplierRepository;
import com.pharmacy.supplier.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;

    @Override
    @Transactional
    public SupplierResponse createSupplier(CreateSupplierRequest request) {
        if (supplierRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Supplier with phone " + request.getPhone() + " already exists");
        }
        if (request.getEmail() != null && supplierRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Supplier with email " + request.getEmail() + " already exists");
        }

        Supplier supplier = Supplier.builder()
                .name(request.getName())
                .contactPerson(request.getContactPerson())
                .email(request.getEmail())
                .phone(request.getPhone())
                .address(request.getAddress())
                .licenseNumber(request.getLicenseNumber())
                .active(true)
                .build();

        return toResponse(supplierRepository.save(supplier));
    }

    @Override
    @Transactional
    public SupplierResponse updateSupplier(Long id, UpdateSupplierRequest request) {
        Supplier supplier = findSupplier(id);

        if (!supplier.getPhone().equals(request.getPhone())
                && supplierRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Phone " + request.getPhone() + " is already in use");
        }
        if (request.getEmail() != null
                && !request.getEmail().equals(supplier.getEmail())
                && supplierRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email " + request.getEmail() + " is already in use");
        }

        supplier.setName(request.getName());
        supplier.setContactPerson(request.getContactPerson());
        supplier.setEmail(request.getEmail());
        supplier.setPhone(request.getPhone());
        supplier.setAddress(request.getAddress());
        supplier.setLicenseNumber(request.getLicenseNumber());

        return toResponse(supplierRepository.save(supplier));
    }

    @Override
    public SupplierResponse getSupplierById(Long id) {
        return toResponse(findSupplier(id));
    }

    @Override
    public Page<SupplierResponse> getAllSuppliers(Pageable pageable) {
        return supplierRepository.findByActiveTrue(pageable).map(this::toResponse);
    }

    @Override
    public Page<SupplierResponse> searchSuppliers(String query, Pageable pageable) {
        return supplierRepository.search(query, pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public void deactivateSupplier(Long id) {
        Supplier supplier = findSupplier(id);
        supplier.setActive(false);
        supplierRepository.save(supplier);
    }

    private Supplier findSupplier(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
    }

    private SupplierResponse toResponse(Supplier s) {
        return SupplierResponse.builder()
                .id(s.getId())
                .name(s.getName())
                .contactPerson(s.getContactPerson())
                .email(s.getEmail())
                .phone(s.getPhone())
                .address(s.getAddress())
                .licenseNumber(s.getLicenseNumber())
                .active(s.isActive())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
