package com.pharmacy.supplier.repository;

import com.pharmacy.supplier.model.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Page<Supplier> findByActiveTrue(Pageable pageable);

    Optional<Supplier> findByPhone(String phone);

    Optional<Supplier> findByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    @Query("SELECT s FROM Supplier s WHERE s.active = true AND " +
           "(LOWER(s.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           " LOWER(s.contactPerson) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           " LOWER(s.email) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           " s.phone LIKE CONCAT('%', :q, '%'))")
    Page<Supplier> search(@Param("q") String query, Pageable pageable);
}
