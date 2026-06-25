package com.pharmacy.report.kafka.consumer;

import com.pharmacy.report.kafka.event.SaleCompletedEvent;
import com.pharmacy.report.metrics.SalesMetricsTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SaleCompletedConsumer {

    private final SalesMetricsTracker metricsTracker;

    @KafkaListener(
        topics = "sale-completed",
        groupId = "report-service-group",
        containerFactory = "saleCompletedKafkaListenerContainerFactory"
    )
    public void consume(SaleCompletedEvent event) {
        log.info("Received sale-completed event — invoice: {}, total: {}",
                event.getInvoiceNumber(), event.getTotalAmount());
        metricsTracker.record(event);
    }
}
