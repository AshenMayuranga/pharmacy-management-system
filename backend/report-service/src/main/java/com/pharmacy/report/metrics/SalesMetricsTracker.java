package com.pharmacy.report.metrics;

import com.pharmacy.report.kafka.event.SaleCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory counters updated by the Kafka sale-completed consumer.
 * Resets automatically when the calendar date changes.
 */
@Slf4j
@Component
public class SalesMetricsTracker {

    private volatile LocalDate currentDate = LocalDate.now();
    private final AtomicLong salesToday       = new AtomicLong(0);
    private final AtomicLong itemsSoldToday   = new AtomicLong(0);
    private final AtomicReference<BigDecimal> revenueToday =
            new AtomicReference<>(BigDecimal.ZERO);
    private volatile LocalDateTime lastUpdated = LocalDateTime.now();

    public synchronized void record(SaleCompletedEvent event) {
        rolloverIfNewDay();

        salesToday.incrementAndGet();
        revenueToday.updateAndGet(r -> r.add(event.getTotalAmount()));

        if (event.getItems() != null) {
            long qty = event.getItems().stream()
                    .mapToLong(i -> i.getQuantity() != null ? i.getQuantity() : 0)
                    .sum();
            itemsSoldToday.addAndGet(qty);
        }

        lastUpdated = LocalDateTime.now();
        log.debug("Metrics updated — sales: {}, revenue: {}",
                salesToday.get(), revenueToday.get());
    }

    public long getSalesToday()         { rolloverIfNewDay(); return salesToday.get(); }
    public BigDecimal getRevenueToday() { rolloverIfNewDay(); return revenueToday.get(); }
    public long getItemsSoldToday()     { rolloverIfNewDay(); return itemsSoldToday.get(); }
    public LocalDate getCurrentDate()   { return currentDate; }
    public LocalDateTime getLastUpdated() { return lastUpdated; }

    private void rolloverIfNewDay() {
        LocalDate today = LocalDate.now();
        if (!today.equals(currentDate)) {
            currentDate = today;
            salesToday.set(0);
            itemsSoldToday.set(0);
            revenueToday.set(BigDecimal.ZERO);
            log.info("Day rollover — metrics reset for {}", today);
        }
    }
}
