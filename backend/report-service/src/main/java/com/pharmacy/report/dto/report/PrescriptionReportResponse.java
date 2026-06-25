package com.pharmacy.report.dto.report;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class PrescriptionReportResponse {
    private long totalPrescriptions;
    private long pending;
    private long partiallyDispensed;
    private long fullyDispensed;
    private long cancelled;
    private long expired;
    private double dispensingRatePercent;
    private Map<String, Long> countByStatus;
}
