package com.pharmacy.report.dto.report;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class SalesReportResponse {
    private LocalDate fromDate;
    private LocalDate toDate;
    private long totalTransactions;
    private BigDecimal totalRevenue;
    private BigDecimal totalDiscountGiven;
    private BigDecimal averageTransactionValue;
    private Map<String, Long> transactionsByPaymentMethod;
    private Map<String, BigDecimal> revenueByPaymentMethod;
    private List<DailySalesEntry> dailyBreakdown;

    @Data
    @Builder
    public static class DailySalesEntry {
        private LocalDate date;
        private long transactions;
        private BigDecimal revenue;
        private BigDecimal discountGiven;
    }
}
