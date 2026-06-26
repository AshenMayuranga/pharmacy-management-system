package com.pharmacy.inventory.controller;

import com.pharmacy.inventory.dto.request.AddStockRequest;
import com.pharmacy.inventory.dto.request.DeductStockRequest;
import com.pharmacy.inventory.dto.request.StockAdjustmentRequest;
import com.pharmacy.inventory.dto.response.InventoryItemResponse;
import com.pharmacy.inventory.dto.response.InventoryTransactionResponse;
import com.pharmacy.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryItemResponse> addStock(@Valid @RequestBody AddStockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.addStock(request));
    }

    @PostMapping("/deduct")
    public ResponseEntity<Void> deductStock(@Valid @RequestBody DeductStockRequest request) {
        inventoryService.deductStockForPrescription(
                request.getMedicineId(), request.getQuantity(), request.getPrescriptionId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/adjust")
    public ResponseEntity<InventoryItemResponse> adjustStock(@PathVariable Long id,
                                                             @Valid @RequestBody StockAdjustmentRequest request) {
        return ResponseEntity.ok(inventoryService.adjustStock(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryItemResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<InventoryItemResponse>> getAll(
            @PageableDefault(size = 20, sort = "lastUpdated", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getAll(pageable));
    }

    @GetMapping("/medicine/{medicineId}")
    public ResponseEntity<List<InventoryItemResponse>> getByMedicineId(@PathVariable Long medicineId) {
        return ResponseEntity.ok(inventoryService.getByMedicineId(medicineId));
    }

    @GetMapping("/medicine/{medicineId}/total-stock")
    public ResponseEntity<Integer> getTotalStock(@PathVariable Long medicineId) {
        return ResponseEntity.ok(inventoryService.getTotalStock(medicineId));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<Page<InventoryItemResponse>> getLowStockItems(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getLowStockItems(pageable));
    }

    @GetMapping("/expiring")
    public ResponseEntity<Page<InventoryItemResponse>> getExpiringItems(
            @RequestParam(defaultValue = "30") int withinDays,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getExpiringItems(withinDays, pageable));
    }

    @GetMapping("/medicine/{medicineId}/transactions")
    public ResponseEntity<Page<InventoryTransactionResponse>> getTransactions(
            @PathVariable Long medicineId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(inventoryService.getTransactionsByMedicine(medicineId, pageable));
    }
}
