package com.pharmacy.notification.config;

import com.pharmacy.notification.kafka.event.ExpiryAlertEvent;
import com.pharmacy.notification.kafka.event.LowStockEvent;
import com.pharmacy.notification.kafka.event.SaleCompletedEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    private Map<String, Object> baseConsumerProps() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return props;
    }

    // ── LowStockEvent ────────────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, LowStockEvent> lowStockConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<LowStockEvent> deserializer = new JsonDeserializer<>(LowStockEvent.class, false);
        return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deserializer);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, LowStockEvent> lowStockKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, LowStockEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(lowStockConsumerFactory());
        return factory;
    }

    // ── ExpiryAlertEvent ─────────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, ExpiryAlertEvent> expiryAlertConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<ExpiryAlertEvent> deserializer = new JsonDeserializer<>(ExpiryAlertEvent.class, false);
        return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deserializer);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ExpiryAlertEvent> expiryAlertKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, ExpiryAlertEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(expiryAlertConsumerFactory());
        return factory;
    }

    // ── SaleCompletedEvent ───────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, SaleCompletedEvent> saleCompletedConsumerFactory() {
        Map<String, Object> props = baseConsumerProps();
        JsonDeserializer<SaleCompletedEvent> deserializer = new JsonDeserializer<>(SaleCompletedEvent.class, false);
        return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deserializer);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, SaleCompletedEvent> saleCompletedKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, SaleCompletedEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(saleCompletedConsumerFactory());
        return factory;
    }
}
