package com.pharmacy.prescription.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class DispensePrescriptionRequest {

    @NotEmpty(message = "At least one item must be dispensed")
    @Valid
    private List<DispenseItemRequest> items;
}
