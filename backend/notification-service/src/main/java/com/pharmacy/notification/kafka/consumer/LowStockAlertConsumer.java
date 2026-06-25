package com.pharmacy.notification.kafka.consumer;

import com.pharmacy.notification.kafka.event.LowStockEvent;
import com.pharmacy.notification.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LowStockAlertConsumer {

    private final EmailNotificationService emailService;

    @KafkaListener(
        topics = "low-stock-alerts",
        groupId = "notification-service-group",
        containerFactory = "lowStockKafkaListenerContainerFactory"
    )
    public void consume(LowStockEvent event) {
        log.warn("LOW STOCK ALERT — Medicine: {} | Batch: {} | Stock: {} | Reorder at: {}",
                event.getMedicineName(), event.getBatchNumber(),
                event.getCurrentStock(), event.getReorderLevel());
        emailService.sendLowStockAlert(event);
    }
}
