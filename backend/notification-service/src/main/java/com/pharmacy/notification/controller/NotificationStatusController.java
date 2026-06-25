package com.pharmacy.notification.controller;

import com.pharmacy.notification.config.NotificationProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationStatusController {

    private final NotificationProperties props;

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "service", "notification-service",
                "emailEnabled", props.isEnabled(),
                "adminAddress", props.getAdminAddress() != null ? props.getAdminAddress() : "not-configured",
                "topics", Map.of(
                        "consuming", new String[]{"low-stock-alerts", "expiry-alerts", "sale-completed"}
                )
        ));
    }
}
