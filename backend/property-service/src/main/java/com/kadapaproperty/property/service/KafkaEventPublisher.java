package com.kadapaproperty.property.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(String topic, String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Kafka publish skipped for topic {} and key {}: {}", topic, key, ex.getMessage());
                    }
                });
        } catch (RuntimeException ex) {
            log.warn("Kafka publish skipped for topic {} and key {}: {}", topic, key, ex.getMessage());
        }
    }
}
