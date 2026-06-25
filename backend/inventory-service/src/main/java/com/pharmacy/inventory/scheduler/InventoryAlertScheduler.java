package com.pharmacy.inventory.scheduler;

import com.pharmacy.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class InventoryAlertScheduler {

    private final InventoryService inventoryService;

    // Runs every day at 8:00 AM
    @Scheduled(cron = "0 0 8 * * *")
    public void publishDailyAlerts() {
        log.info("Running daily inventory alert check...");
        inventoryService.checkAndPublishAlerts();
        log.info("Daily inventory alert check completed.");
    }
}
