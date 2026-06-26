package com.pharmacy.sales.dto.request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PrescriptionItemQuantityRequest {

    private Long medicineId;
    private Integer quantityToAdd;
}
