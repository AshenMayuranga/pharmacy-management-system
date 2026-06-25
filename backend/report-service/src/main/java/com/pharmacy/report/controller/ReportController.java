package com.pharmacy.report.controller;

import com.pharmacy.report.dto.report.InventoryReportResponse;
import com.pharmacy.report.dto.report.LiveMetricsResponse;
import com.pharmacy.report.dto.report.PrescriptionReportResponse;
import com.pharmacy.report.dto.report.SalesReportResponse;
import com.pharmacy.report.service.InventoryReportService;
import com.pharmacy.report.service.PrescriptionReportService;
import com.pharmacy.report.service.SalesReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final SalesReportService      salesReportService;
    private final InventoryReportService  inventoryReportService;
    private final PrescriptionReportService prescriptionReportService;

    // ── Sales ─────────────────────────────────────────────────────────────────

    /**
     * Sales report for a date range (calls sales-service for each day).
     * Default: current month.
     */
    @GetMapping("/sales")
    public ResponseEntity<SalesReportResponse> getSalesReport(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        LocalDate start = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate end   = to   != null ? to   : LocalDate.now();
        return ResponseEntity.ok(salesReportService.generateRangeReport(start, end));
    }

    /**
     * Live in-process metrics fed by Kafka — resets each midnight.
     */
    @GetMapping("/sales/live")
    public ResponseEntity<LiveMetricsResponse> getLiveMetrics() {
        return ResponseEntity.ok(salesReportService.getLiveMetrics());
    }

    // ── Inventory ─────────────────────────────────────────────────────────────

    /**
     * Inventory health report: low-stock and expiring items.
     * expiryDays controls the look-ahead window for expiry (default 30).
     */
    @GetMapping("/inventory")
    public ResponseEntity<InventoryReportResponse> getInventoryReport(
            @RequestParam(defaultValue = "30") int expiryDays) {
        return ResponseEntity.ok(inventoryReportService.generateInventoryReport(expiryDays));
    }

    // ── Prescriptions ─────────────────────────────────────────────────────────

    /**
     * Prescription status breakdown and dispensing rate.
     */
    @GetMapping("/prescriptions")
    public ResponseEntity<PrescriptionReportResponse> getPrescriptionReport() {
        return ResponseEntity.ok(prescriptionReportService.generatePrescriptionReport());
    }

    // ── Dashboard ─────────────────────────────────────────────────────────────

    /**
     * Combined daily snapshot: today's sales + inventory health + prescription summary.
     */
    @GetMapping("/dashboard")
    public ResponseEntity<Object> getDashboard() {
        LiveMetricsResponse        live        = salesReportService.getLiveMetrics();
        InventoryReportResponse    inventory   = inventoryReportService.generateInventoryReport(30);
        PrescriptionReportResponse prescriptions = prescriptionReportService.generatePrescriptionReport();

        return ResponseEntity.ok(java.util.Map.of(
                "liveMetrics",    live,
                "inventory",      inventory,
                "prescriptions",  prescriptions
        ));
    }
}
