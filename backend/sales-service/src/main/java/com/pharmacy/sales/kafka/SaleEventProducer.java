package com.pharmacy.sales.kafka;

import com.pharmacy.sales.kafka.event.SaleCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SaleEventProducer {

    private static final String SALE_COMPLETED_TOPIC = "sale-completed";

    private final KafkaTemplate<String, SaleCompletedEvent> kafkaTemplate;

    public void publishSaleCompleted(SaleCompletedEvent event) {
        kafkaTemplate.send(SALE_COMPLETED_TOPIC, event.getInvoiceNumber(), event);
        log.info("Published sale-completed event for invoice: {}", event.getInvoiceNumber());
    }
}
