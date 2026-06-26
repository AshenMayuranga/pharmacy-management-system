package com.pharmacy.prescription.client;

import com.pharmacy.prescription.dto.request.DeductStockRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @PostMapping("/inventory/deduct")
    void deductStock(@RequestBody DeductStockRequest request);
}
