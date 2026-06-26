package com.pharmacy.sales.dto.request;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UpdatePrescriptionQuantitiesRequest {

    private List<PrescriptionItemQuantityRequest> items;
}
