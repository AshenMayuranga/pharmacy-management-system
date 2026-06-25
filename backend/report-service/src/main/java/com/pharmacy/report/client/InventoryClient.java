package com.pharmacy.report.client;

import com.pharmacy.report.dto.mirror.InventoryItemMirror;
import com.pharmacy.report.dto.mirror.PagedResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @GetMapping("/inventory/low-stock")
    PagedResponse<InventoryItemMirror> getLowStockItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size);

    @GetMapping("/inventory/expiring")
    PagedResponse<InventoryItemMirror> getExpiringItems(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size);

    @GetMapping("/inventory")
    PagedResponse<InventoryItemMirror> getAllInventory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "1") int size);
}
