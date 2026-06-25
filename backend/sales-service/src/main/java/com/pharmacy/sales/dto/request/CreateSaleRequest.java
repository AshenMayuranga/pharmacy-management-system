package com.pharmacy.sales.dto.request;

import com.pharmacy.sales.model.Sale;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateSaleRequest {

    private Long patientId;

    private Long prescriptionId;

    @NotNull(message = "Cashier ID is required")
    private Long cashierId;

    @NotEmpty(message = "Sale must have at least one item")
    @Valid
    private List<SaleItemRequest> items;

    @NotNull(message = "Payment method is required")
    private Sale.PaymentMethod paymentMethod;

    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    @DecimalMax(value = "100.00", message = "Discount cannot exceed 100%")
    private BigDecimal discountPercent = BigDecimal.ZERO;

    private String notes;
}
