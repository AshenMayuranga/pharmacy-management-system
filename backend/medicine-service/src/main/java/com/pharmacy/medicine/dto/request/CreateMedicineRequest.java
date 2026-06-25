package com.pharmacy.medicine.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateMedicineRequest {

    @NotBlank(message = "Medicine name is required")
    private String name;

    @NotBlank(message = "Generic name is required")
    private String genericName;

    private String brand;

    @NotBlank(message = "Category is required")
    private String category;

    @NotBlank(message = "Dosage form is required")
    private String dosageForm;

    private String strength;

    private String description;

    private String manufacturer;

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.01", message = "Unit price must be greater than 0")
    private BigDecimal unitPrice;

    private boolean requiresPrescription = false;
}
