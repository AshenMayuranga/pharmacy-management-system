package com.pharmacy.inventory.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_items")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long medicineId;

    @Column(nullable = false, unique = true)
    private String batchNumber;

    @Column(nullable = false)
    private Integer quantityInStock;

    @Column(nullable = false)
    private Integer reorderLevel;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private LocalDate manufactureDate;

    private Long supplierId;

    @UpdateTimestamp
    private LocalDateTime lastUpdated;
}
