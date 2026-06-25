package com.pharmacy.inventory.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_transactions")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long inventoryItemId;

    @Column(nullable = false)
    private Long medicineId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(nullable = false)
    private Integer quantity;

    private String reason;

    private Long referenceId;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum TransactionType {
        STOCK_IN,
        STOCK_OUT,
        ADJUSTMENT
    }
}
