package com.pharmacy.inventory.kafka;

import com.pharmacy.inventory.kafka.event.ExpiryAlertEvent;
import com.pharmacy.inventory.kafka.event.LowStockEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventProducer {

    private static final String LOW_STOCK_TOPIC  = "low-stock-alerts";
    private static final String EXPIRY_TOPIC     = "expiry-alerts";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendLowStockAlert(LowStockEvent event) {
        log.info("Sending low-stock alert for medicine: {}", event.getMedicineName());
        kafkaTemplate.send(LOW_STOCK_TOPIC, String.valueOf(event.getMedicineId()), event);
    }

    public void sendExpiryAlert(ExpiryAlertEvent event) {
        log.info("Sending expiry alert for medicine: {}, batch: {}", event.getMedicineName(), event.getBatchNumber());
        kafkaTemplate.send(EXPIRY_TOPIC, String.valueOf(event.getMedicineId()), event);
    }
}
