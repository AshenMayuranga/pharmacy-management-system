package com.pharmacy.report.service;

import com.pharmacy.report.client.InventoryClient;
import com.pharmacy.report.dto.mirror.InventoryItemMirror;
import com.pharmacy.report.dto.mirror.PagedResponse;
import com.pharmacy.report.dto.report.InventoryReportResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryReportService {

    private final InventoryClient inventoryClient;

    public InventoryReportResponse generateInventoryReport(int expiryDays) {
        long totalBatches = 0;
        List<InventoryItemMirror> lowStockItems  = Collections.emptyList();
        List<InventoryItemMirror> expiringItems  = Collections.emptyList();

        try {
            PagedResponse<InventoryItemMirror> allInventory =
                    inventoryClient.getAllInventory(0, 1);
            totalBatches = allInventory.getTotalElements();
        } catch (Exception e) {
            log.warn("Could not fetch total inventory count: {}", e.getMessage());
        }

        try {
            PagedResponse<InventoryItemMirror> lowStock =
                    inventoryClient.getLowStockItems(0, 200);
            lowStockItems = lowStock.getContent() != null ? lowStock.getContent() : Collections.emptyList();
        } catch (Exception e) {
            log.warn("Could not fetch low-stock items: {}", e.getMessage());
        }

        try {
            PagedResponse<InventoryItemMirror> expiring =
                    inventoryClient.getExpiringItems(expiryDays, 0, 200);
            expiringItems = expiring.getContent() != null ? expiring.getContent() : Collections.emptyList();
        } catch (Exception e) {
            log.warn("Could not fetch expiring items: {}", e.getMessage());
        }

        long expiringIn7  = expiringItems.stream()
                .filter(i -> i.getDaysUntilExpiry() != null && i.getDaysUntilExpiry() <= 7)
                .count();

        return InventoryReportResponse.builder()
                .totalBatches(totalBatches)
                .lowStockCount(lowStockItems.size())
                .expiringWithin30DaysCount(expiringItems.size())
                .expiringWithin7DaysCount(expiringIn7)
                .lowStockItems(lowStockItems)
                .expiringItems(expiringItems)
                .build();
    }
}
