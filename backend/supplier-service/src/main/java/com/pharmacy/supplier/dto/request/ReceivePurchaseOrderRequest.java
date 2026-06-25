package com.pharmacy.supplier.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ReceivePurchaseOrderRequest {

    @NotEmpty(message = "At least one received item is required")
    @Valid
    private List<ReceiveItemRequest> items;

    private String notes;
}
