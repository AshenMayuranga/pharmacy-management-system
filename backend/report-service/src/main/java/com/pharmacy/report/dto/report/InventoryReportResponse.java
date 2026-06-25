package com.pharmacy.report.dto.report;

import com.pharmacy.report.dto.mirror.InventoryItemMirror;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class InventoryReportResponse {
    private long totalBatches;
    private long lowStockCount;
    private long expiringWithin30DaysCount;
    private long expiringWithin7DaysCount;
    private List<InventoryItemMirror> lowStockItems;
    private List<InventoryItemMirror> expiringItems;
}
