package com.pharmacy.report.dto.report;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class LiveMetricsResponse {
    private LocalDate date;
    private long salesToday;
    private BigDecimal revenueToday;
    private long totalItemsSoldToday;
    private LocalDateTime lastUpdated;
}
