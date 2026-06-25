package com.pharmacy.inventory.dto.response;

import com.pharmacy.inventory.model.InventoryTransaction.TransactionType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class InventoryTransactionResponse {
    private Long id;
    private Long inventoryItemId;
    private Long medicineId;
    private TransactionType type;
    private Integer quantity;
    private String reason;
    private Long referenceId;
    private LocalDateTime createdAt;
}
