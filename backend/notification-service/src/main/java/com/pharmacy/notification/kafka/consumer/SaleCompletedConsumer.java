package com.pharmacy.notification.kafka.consumer;

import com.pharmacy.notification.kafka.event.SaleCompletedEvent;
import com.pharmacy.notification.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SaleCompletedConsumer {

    private final EmailNotificationService emailService;

    @KafkaListener(
        topics = "sale-completed",
        groupId = "notification-service-group",
        containerFactory = "saleCompletedKafkaListenerContainerFactory"
    )
    public void consume(SaleCompletedEvent event) {
        log.info("SALE COMPLETED — Invoice: {} | Total: {} | Items: {}",
                event.getInvoiceNumber(), event.getTotalAmount(),
                event.getItems() != null ? event.getItems().size() : 0);
        emailService.sendSaleCompletedNotification(event);
    }
}
