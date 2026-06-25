package com.pharmacy.sales.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
public class DailySummaryResponse {
    private LocalDate date;
    private Long totalTransactions;
    private BigDecimal totalRevenue;
    private BigDecimal totalDiscountGiven;
    private Map<String, Long> transactionsByPaymentMethod;
    private Map<String, BigDecimal> revenueByPaymentMethod;
}
