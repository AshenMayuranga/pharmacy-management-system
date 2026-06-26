package com.pharmacy.prescription.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UpdateQuantitiesRequest {

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<UpdateQuantityItem> items;
}
