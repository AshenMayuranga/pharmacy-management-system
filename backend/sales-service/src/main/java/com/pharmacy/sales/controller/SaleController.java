package com.pharmacy.sales.controller;

import com.pharmacy.sales.dto.request.CreateSaleRequest;
import com.pharmacy.sales.dto.response.DailySummaryResponse;
import com.pharmacy.sales.dto.response.SaleResponse;
import com.pharmacy.sales.service.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    public ResponseEntity<SaleResponse> createSale(@Valid @RequestBody CreateSaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.createSale(request));
    }

    @GetMapping
    public ResponseEntity<Page<SaleResponse>> getAllSales(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(saleService.getAllSales(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleResponse> getSaleById(@PathVariable Long id) {
        return ResponseEntity.ok(saleService.getSaleById(id));
    }

    @GetMapping("/invoice/{invoiceNumber}")
    public ResponseEntity<SaleResponse> getSaleByInvoiceNumber(@PathVariable String invoiceNumber) {
        return ResponseEntity.ok(saleService.getSaleByInvoiceNumber(invoiceNumber));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<Page<SaleResponse>> getSalesByPatient(
            @PathVariable Long patientId,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(saleService.getSalesByPatient(patientId, pageable));
    }

    @GetMapping("/cashier/{cashierId}")
    public ResponseEntity<Page<SaleResponse>> getSalesByCashier(
            @PathVariable Long cashierId,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(saleService.getSalesByCashier(cashierId, pageable));
    }

    @PutMapping("/{id}/void")
    public ResponseEntity<SaleResponse> voidSale(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "No reason provided");
        return ResponseEntity.ok(saleService.voidSale(id, reason));
    }

    @PutMapping("/{id}/refund")
    public ResponseEntity<SaleResponse> refundSale(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String reason = body.getOrDefault("reason", "No reason provided");
        return ResponseEntity.ok(saleService.refundSale(id, reason));
    }

    @GetMapping("/summary/daily")
    public ResponseEntity<DailySummaryResponse> getDailySummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(saleService.getDailySummary(targetDate));
    }
}
