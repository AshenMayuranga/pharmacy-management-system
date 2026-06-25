package com.pharmacy.medicine.repository;

import com.pharmacy.medicine.model.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    Optional<Medicine> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    Page<Medicine> findByActiveTrue(Pageable pageable);

    Page<Medicine> findByCategoryIgnoreCaseAndActiveTrue(String category, Pageable pageable);

    List<Medicine> findByCategoryIgnoreCaseAndActiveTrue(String category);

    Page<Medicine> findByRequiresPrescriptionAndActiveTrue(boolean requiresPrescription, Pageable pageable);

    @Query("""
            SELECT m FROM Medicine m
            WHERE m.active = true AND (
                LOWER(m.name)        LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                LOWER(m.genericName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                LOWER(m.brand)       LIKE LOWER(CONCAT('%', :keyword, '%'))
            )
            """)
    Page<Medicine> search(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT DISTINCT m.category FROM Medicine m WHERE m.active = true ORDER BY m.category")
    List<String> findAllCategories();
}
