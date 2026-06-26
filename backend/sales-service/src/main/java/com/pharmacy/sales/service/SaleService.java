package com.pharmacy.sales.service;

import com.pharmacy.sales.dto.request.CreateSaleRequest;
import com.pharmacy.sales.dto.response.DailySummaryResponse;
import com.pharmacy.sales.dto.response.SaleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface SaleService {

    SaleResponse createSale(CreateSaleRequest request);

    SaleResponse getSaleById(Long id);

    SaleResponse getSaleByInvoiceNumber(String invoiceNumber);

    Page<SaleResponse> getAllSales(Pageable pageable);

    Page<SaleResponse> getSalesByPatient(Long patientId, Pageable pageable);

    Page<SaleResponse> getSalesByCashier(Long cashierId, Pageable pageable);

    SaleResponse voidSale(Long id, String reason);

    SaleResponse refundSale(Long id, String reason);

    DailySummaryResponse getDailySummary(LocalDate date);
}
