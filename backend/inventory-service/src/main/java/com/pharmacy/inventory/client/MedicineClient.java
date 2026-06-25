package com.pharmacy.inventory.client;

import com.pharmacy.inventory.dto.response.MedicineResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "medicine-service")
public interface MedicineClient {

    @GetMapping("/medicines/{id}")
    MedicineResponse getMedicineById(@PathVariable Long id);
}
