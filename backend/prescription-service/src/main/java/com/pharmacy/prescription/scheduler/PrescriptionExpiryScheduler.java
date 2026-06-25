package com.pharmacy.prescription.scheduler;

import com.pharmacy.prescription.service.PrescriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class PrescriptionExpiryScheduler {

    private final PrescriptionService prescriptionService;

    // Runs every day at midnight
    @Scheduled(cron = "0 0 0 * * *")
    public void markExpiredPrescriptions() {
        log.info("Running prescription expiry check...");
        prescriptionService.expireOldPrescriptions();
    }
}
