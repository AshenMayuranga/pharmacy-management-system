package com.pharmacy.prescription.client;

import com.pharmacy.prescription.dto.response.MedicineResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "medicine-service")
public interface MedicineClient {

    @GetMapping("/medicines/{id}")
    MedicineResponse getMedicineById(@PathVariable Long id);
}
