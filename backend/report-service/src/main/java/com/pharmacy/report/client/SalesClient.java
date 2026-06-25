package com.pharmacy.report.client;

import com.pharmacy.report.dto.mirror.PagedResponse;
import com.pharmacy.report.dto.mirror.SaleDailySummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Map;

@FeignClient(name = "sales-service")
public interface SalesClient {

    @GetMapping("/sales/summary/daily")
    SaleDailySummary getDailySummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date);

    @GetMapping("/sales")
    PagedResponse<Map<String, Object>> getSales(
            @RequestParam int page,
            @RequestParam int size);
}
