package com.pharmacy.inventory.kafka;

import com.pharmacy.inventory.kafka.event.SaleCompletedEvent;
import com.pharmacy.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SaleEventConsumer {

    private final InventoryService inventoryService;

    @KafkaListener(topics = "sale-completed", groupId = "inventory-service-group")
    public void onSaleCompleted(SaleCompletedEvent event) {
        log.info("Received sale-completed event for saleId: {}", event.getSaleId());
        event.getItems().forEach(item ->
                inventoryService.deductStockForSale(item.getMedicineId(), item.getQuantity(), event.getSaleId())
        );
    }
}
