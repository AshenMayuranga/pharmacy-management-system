package com.pharmacy.prescription.dto.request;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class DeductStockRequest {

    private Long medicineId;
    private Integer quantity;
    private Long prescriptionId;
    private String reason;
}
