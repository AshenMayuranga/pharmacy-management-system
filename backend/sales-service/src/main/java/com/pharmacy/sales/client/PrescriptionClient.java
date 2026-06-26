package com.pharmacy.sales.client;

import com.pharmacy.sales.dto.request.UpdatePrescriptionQuantitiesRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "prescription-service")
public interface PrescriptionClient {

    @PutMapping("/prescriptions/{id}/update-quantities")
    void updateDispensedQuantities(@PathVariable Long id,
                                   @RequestBody UpdatePrescriptionQuantitiesRequest request);
}
