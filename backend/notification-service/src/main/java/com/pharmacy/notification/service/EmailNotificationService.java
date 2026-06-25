package com.pharmacy.notification.service;

import com.pharmacy.notification.config.NotificationProperties;
import com.pharmacy.notification.kafka.event.ExpiryAlertEvent;
import com.pharmacy.notification.kafka.event.LowStockEvent;
import com.pharmacy.notification.kafka.event.SaleCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final NotificationProperties props;

    public void sendLowStockAlert(LowStockEvent event) {
        String subject = "[ALERT] Low Stock: " + event.getMedicineName();
        String body = String.format(
                "Low Stock Alert\n\n" +
                "Medicine   : %s (ID: %d)\n" +
                "Batch      : %s\n" +
                "In Stock   : %d units\n" +
                "Reorder At : %d units\n\n" +
                "Please raise a purchase order to replenish stock.",
                event.getMedicineName(), event.getMedicineId(),
                event.getBatchNumber(),
                event.getCurrentStock(),
                event.getReorderLevel());

        sendToAdmin(subject, body);
    }

    public void sendExpiryAlert(ExpiryAlertEvent event) {
        String subject = String.format("[ALERT] Expiring Soon: %s (%d days)",
                event.getMedicineName(), event.getDaysUntilExpiry());
        String body = String.format(
                "Medicine Expiry Alert\n\n" +
                "Medicine        : %s (ID: %d)\n" +
                "Batch           : %s\n" +
                "Quantity        : %d units\n" +
                "Expiry Date     : %s\n" +
                "Days Until Expiry: %d\n\n" +
                "Please take appropriate action before this stock expires.",
                event.getMedicineName(), event.getMedicineId(),
                event.getBatchNumber(),
                event.getQuantityInStock(),
                event.getExpiryDate(),
                event.getDaysUntilExpiry());

        sendToAdmin(subject, body);
    }

    public void sendSaleCompletedNotification(SaleCompletedEvent event) {
        String subject = "Sale Completed - Invoice " + event.getInvoiceNumber();
        String body = String.format(
                "Sale Completed\n\n" +
                "Invoice    : %s\n" +
                "Sale ID    : %d\n" +
                "Total      : %.2f\n" +
                "Items      : %d\n" +
                "Completed  : %s\n",
                event.getInvoiceNumber(),
                event.getSaleId(),
                event.getTotalAmount(),
                event.getItems() != null ? event.getItems().size() : 0,
                event.getCompletedAt());

        sendToAdmin(subject, body);
    }

    private void sendToAdmin(String subject, String body) {
        if (!props.isEnabled()) {
            log.info("[EMAIL-SKIPPED] To: {} | Subject: {}", props.getAdminAddress(), subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(props.getFromAddress());
            message.setTo(props.getAdminAddress());
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {} — {}", props.getAdminAddress(), subject);
        } catch (MailException ex) {
            log.error("Failed to send email '{}': {}", subject, ex.getMessage());
        }
    }
}
