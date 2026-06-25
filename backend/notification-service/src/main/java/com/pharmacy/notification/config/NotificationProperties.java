package com.pharmacy.notification.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "notification.email")
public class NotificationProperties {
    private boolean enabled = false;
    private String adminAddress;
    private String fromAddress;
}
