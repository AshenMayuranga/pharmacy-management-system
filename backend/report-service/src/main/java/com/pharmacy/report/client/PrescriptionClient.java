package com.pharmacy.report.client;

import com.pharmacy.report.dto.mirror.PagedResponse;
import com.pharmacy.report.dto.mirror.PrescriptionMirror;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "prescription-service")
public interface PrescriptionClient {

    @GetMapping("/prescriptions/status/{status}")
    PagedResponse<PrescriptionMirror> getByStatus(
            @PathVariable String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "1") int size);

    @GetMapping("/prescriptions")
    PagedResponse<PrescriptionMirror> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "1") int size);
}
