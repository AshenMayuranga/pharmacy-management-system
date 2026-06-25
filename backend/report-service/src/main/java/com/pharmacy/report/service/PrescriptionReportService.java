package com.pharmacy.report.service;

import com.pharmacy.report.client.PrescriptionClient;
import com.pharmacy.report.dto.report.PrescriptionReportResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrescriptionReportService {

    private final PrescriptionClient prescriptionClient;

    private static final String[] STATUSES =
            {"PENDING", "PARTIALLY_DISPENSED", "DISPENSED", "CANCELLED", "EXPIRED"};

    public PrescriptionReportResponse generatePrescriptionReport() {
        Map<String, Long> countByStatus = new LinkedHashMap<>();
        long total = 0;

        // Fetch count-only (size=1) for each status — totalElements is what we need
        for (String status : STATUSES) {
            try {
                long count = prescriptionClient.getByStatus(status, 0, 1).getTotalElements();
                countByStatus.put(status, count);
                total += count;
            } catch (Exception e) {
                log.warn("Could not fetch prescription count for status {}: {}", status, e.getMessage());
                countByStatus.put(status, 0L);
            }
        }

        long pending           = countByStatus.getOrDefault("PENDING", 0L);
        long partiallyDispensed = countByStatus.getOrDefault("PARTIALLY_DISPENSED", 0L);
        long dispensed         = countByStatus.getOrDefault("DISPENSED", 0L);
        long cancelled         = countByStatus.getOrDefault("CANCELLED", 0L);
        long expired           = countByStatus.getOrDefault("EXPIRED", 0L);

        // Dispensing rate = fully dispensed / (total excluding cancelled)
        long dispensable = total - cancelled;
        double dispensingRate = dispensable > 0
                ? (double) dispensed / dispensable * 100.0
                : 0.0;

        return PrescriptionReportResponse.builder()
                .totalPrescriptions(total)
                .pending(pending)
                .partiallyDispensed(partiallyDispensed)
                .fullyDispensed(dispensed)
                .cancelled(cancelled)
                .expired(expired)
                .dispensingRatePercent(Math.round(dispensingRate * 100.0) / 100.0)
                .countByStatus(countByStatus)
                .build();
    }
}
