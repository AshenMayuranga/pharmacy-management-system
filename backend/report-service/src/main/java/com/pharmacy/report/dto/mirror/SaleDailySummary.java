package com.pharmacy.report.dto.mirror;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
public class SaleDailySummary {
    private LocalDate date;
    private Long totalTransactions;
    private BigDecimal totalRevenue;
    private BigDecimal totalDiscountGiven;
    private Map<String, Long> transactionsByPaymentMethod;
    private Map<String, BigDecimal> revenueByPaymentMethod;
}
