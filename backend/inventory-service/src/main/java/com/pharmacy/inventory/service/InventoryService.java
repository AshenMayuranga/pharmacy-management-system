package com.pharmacy.inventory.service;

import com.pharmacy.inventory.dto.request.AddStockRequest;
import com.pharmacy.inventory.dto.request.StockAdjustmentRequest;
import com.pharmacy.inventory.dto.response.InventoryItemResponse;
import com.pharmacy.inventory.dto.response.InventoryTransactionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface InventoryService {
    InventoryItemResponse addStock(AddStockRequest request);
    InventoryItemResponse adjustStock(Long id, StockAdjustmentRequest request);
    InventoryItemResponse getById(Long id);
    Page<InventoryItemResponse> getAll(Pageable pageable);
    List<InventoryItemResponse> getByMedicineId(Long medicineId);
    Page<InventoryItemResponse> getLowStockItems(Pageable pageable);
    Page<InventoryItemResponse> getExpiringItems(int withinDays, Pageable pageable);
    Page<InventoryTransactionResponse> getTransactionsByMedicine(Long medicineId, Pageable pageable);
    Integer getTotalStock(Long medicineId);
    void deductStockForSale(Long medicineId, Integer quantity, Long saleId);
    void deductStockForPrescription(Long medicineId, Integer quantity, Long prescriptionId);
    void checkAndPublishAlerts();
}
