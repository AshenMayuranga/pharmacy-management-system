package com.pharmacy.notification.kafka.consumer;

import com.pharmacy.notification.kafka.event.ExpiryAlertEvent;
import com.pharmacy.notification.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiryAlertConsumer {

    private final EmailNotificationService emailService;

    @KafkaListener(
        topics = "expiry-alerts",
        groupId = "notification-service-group",
        containerFactory = "expiryAlertKafkaListenerContainerFactory"
    )
    public void consume(ExpiryAlertEvent event) {
        log.warn("EXPIRY ALERT — Medicine: {} | Batch: {} | Expires: {} ({} days)",
                event.getMedicineName(), event.getBatchNumber(),
                event.getExpiryDate(), event.getDaysUntilExpiry());
        emailService.sendExpiryAlert(event);
    }
}
