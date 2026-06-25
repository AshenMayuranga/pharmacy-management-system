package com.pharmacy.inventory.repository;

import com.pharmacy.inventory.model.InventoryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

    List<InventoryItem> findByMedicineId(Long medicineId);

    Optional<InventoryItem> findByBatchNumber(String batchNumber);

    boolean existsByBatchNumber(String batchNumber);

    // Items where current stock is at or below reorder level
    @Query("SELECT i FROM InventoryItem i WHERE i.quantityInStock <= i.reorderLevel")
    List<InventoryItem> findLowStockItems();

    @Query("SELECT i FROM InventoryItem i WHERE i.quantityInStock <= i.reorderLevel")
    Page<InventoryItem> findLowStockItems(Pageable pageable);

    // Items expiring within the given number of days
    @Query("SELECT i FROM InventoryItem i WHERE i.expiryDate <= :thresholdDate AND i.quantityInStock > 0")
    List<InventoryItem> findExpiringItems(@Param("thresholdDate") LocalDate thresholdDate);

    @Query("SELECT i FROM InventoryItem i WHERE i.expiryDate <= :thresholdDate AND i.quantityInStock > 0")
    Page<InventoryItem> findExpiringItems(@Param("thresholdDate") LocalDate thresholdDate, Pageable pageable);

    // Total stock for a medicine across all batches
    @Query("SELECT COALESCE(SUM(i.quantityInStock), 0) FROM InventoryItem i WHERE i.medicineId = :medicineId")
    Integer getTotalStockByMedicineId(@Param("medicineId") Long medicineId);

    // Oldest non-expired batch for dispensing (FEFO - First Expired First Out)
    @Query("""
            SELECT i FROM InventoryItem i
            WHERE i.medicineId = :medicineId
              AND i.quantityInStock > 0
              AND i.expiryDate > :today
            ORDER BY i.expiryDate ASC
            """)
    List<InventoryItem> findAvailableBatchesByMedicineId(
            @Param("medicineId") Long medicineId,
            @Param("today") LocalDate today);
}
