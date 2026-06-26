package com.pharmacy.report.service;

import com.pharmacy.report.client.SalesClient;
import com.pharmacy.report.dto.mirror.SaleDailySummary;
import com.pharmacy.report.dto.report.LiveMetricsResponse;
import com.pharmacy.report.dto.report.SalesReportResponse;
import com.pharmacy.report.metrics.SalesMetricsTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesReportService {

    private final SalesClient salesClient;
    private final SalesMetricsTracker metricsTracker;

    public SalesReportResponse generateRangeReport(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' date must not be after 'to' date");
        }

        long totalTransactions = 0;
        BigDecimal totalRevenue    = BigDecimal.ZERO;
        BigDecimal totalDiscount   = BigDecimal.ZERO;
        Map<String, Long>       txByMethod      = new HashMap<>();
        Map<String, BigDecimal> revenueByMethod = new HashMap<>();
        List<SalesReportResponse.DailySalesEntry> daily = new ArrayList<>();

        // Iterate day by day and call sales-service for each date
        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            try {
                SaleDailySummary summary = salesClient.getDailySummary(cursor);
                long dayTx  = summary.getTotalTransactions() != null ? summary.getTotalTransactions() : 0;
                BigDecimal dayRev  = summary.getTotalRevenue()    != null ? summary.getTotalRevenue()    : BigDecimal.ZERO;
                BigDecimal dayDisc = summary.getTotalDiscountGiven() != null ? summary.getTotalDiscountGiven() : BigDecimal.ZERO;

                totalTransactions += dayTx;
                totalRevenue    = totalRevenue.add(dayRev);
                totalDiscount   = totalDiscount.add(dayDisc);

                if (summary.getTransactionsByPaymentMethod() != null) {
                    summary.getTransactionsByPaymentMethod().forEach((method, count) ->
                            txByMethod.merge(method, count, Long::sum));
                }
                if (summary.getRevenueByPaymentMethod() != null) {
                    summary.getRevenueByPaymentMethod().forEach((method, amount) ->
                            revenueByMethod.merge(method, amount, BigDecimal::add));
                }

                daily.add(SalesReportResponse.DailySalesEntry.builder()
                        .date(cursor)
                        .transactions(dayTx)
                        .revenue(dayRev)
                        .discountGiven(dayDisc)
                        .build());

            } catch (Exception e) {
                log.warn("Could not fetch daily summary for {}: {}", cursor, e.getMessage());
                daily.add(SalesReportResponse.DailySalesEntry.builder()
                        .date(cursor)
                        .transactions(0)
                        .revenue(BigDecimal.ZERO)
                        .discountGiven(BigDecimal.ZERO)
                        .build());
            }
            cursor = cursor.plusDays(1);
        }

        BigDecimal avgTx = totalTransactions > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalTransactions), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return SalesReportResponse.builder()
                .fromDate(from)
                .toDate(to)
                .totalTransactions(totalTransactions)
                .totalRevenue(totalRevenue)
                .totalDiscountGiven(totalDiscount)
                .averageTransactionValue(avgTx)
                .transactionsByPaymentMethod(txByMethod)
                .revenueByPaymentMethod(revenueByMethod)
                .dailyBreakdown(daily)
                .build();
    }

    public LiveMetricsResponse getLiveMetrics() {
        return LiveMetricsResponse.builder()
                .date(metricsTracker.getCurrentDate())
                .salesToday(metricsTracker.getSalesToday())
                .revenueToday(metricsTracker.getRevenueToday())
                .totalItemsSoldToday(metricsTracker.getItemsSoldToday())
                .lastUpdated(metricsTracker.getLastUpdated())
                .build();
    }
}
