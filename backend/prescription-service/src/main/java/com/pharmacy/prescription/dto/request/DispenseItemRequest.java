package com.pharmacy.prescription.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DispenseItemRequest {

    @NotNull(message = "Medicine ID is required")
    private Long medicineId;

    @NotNull(message = "Quantity to dispense is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantityToDispense;
}
