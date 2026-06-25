package com.pharmacy.supplier.client;

import com.pharmacy.supplier.dto.request.AddStockRequest;
import com.pharmacy.supplier.dto.response.InventoryItemResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @PostMapping("/inventory")
    InventoryItemResponse addStock(@RequestBody AddStockRequest request);
}
