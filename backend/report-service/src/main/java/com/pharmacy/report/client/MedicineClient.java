package com.pharmacy.report.client;

import com.pharmacy.report.dto.mirror.MedicineMirror;
import com.pharmacy.report.dto.mirror.PagedResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "medicine-service")
public interface MedicineClient {

    @GetMapping("/medicines")
    PagedResponse<MedicineMirror> getAllMedicines(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "1") int size);
}
