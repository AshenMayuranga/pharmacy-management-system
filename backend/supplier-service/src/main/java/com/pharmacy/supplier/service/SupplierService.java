package com.pharmacy.supplier.service;

import com.pharmacy.supplier.dto.request.CreateSupplierRequest;
import com.pharmacy.supplier.dto.request.UpdateSupplierRequest;
import com.pharmacy.supplier.dto.response.SupplierResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SupplierService {

    SupplierResponse createSupplier(CreateSupplierRequest request);

    SupplierResponse updateSupplier(Long id, UpdateSupplierRequest request);

    SupplierResponse getSupplierById(Long id);

    Page<SupplierResponse> getAllSuppliers(Pageable pageable);

    Page<SupplierResponse> searchSuppliers(String query, Pageable pageable);

    void deactivateSupplier(Long id);
}
