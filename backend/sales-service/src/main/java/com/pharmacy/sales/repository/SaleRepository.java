package com.pharmacy.sales.repository;

import com.pharmacy.sales.model.Sale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    Page<Sale> findByPatientId(Long patientId, Pageable pageable);

    Page<Sale> findByCashierId(Long cashierId, Pageable pageable);

    Page<Sale> findByStatus(Sale.SaleStatus status, Pageable pageable);

    List<Sale> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM Sale s WHERE s.createdAt BETWEEN :start AND :end AND s.status = 'COMPLETED'")
    BigDecimal sumTotalByDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.createdAt BETWEEN :start AND :end AND s.status = 'COMPLETED'")
    Long countByDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT s.paymentMethod, COUNT(s), SUM(s.totalAmount) FROM Sale s " +
           "WHERE s.createdAt BETWEEN :start AND :end AND s.status = 'COMPLETED' " +
           "GROUP BY s.paymentMethod")
    List<Object[]> getSalesByPaymentMethod(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    boolean existsByInvoiceNumber(String invoiceNumber);
}
