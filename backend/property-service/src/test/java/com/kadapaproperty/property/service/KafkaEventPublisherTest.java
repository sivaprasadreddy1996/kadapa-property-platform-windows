package com.kadapaproperty.property.service;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KafkaEventPublisherTest {

    @Test
    void swallowsImmediateKafkaFailures() {
        KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send("property.created", "property-1", Map.of("id", "property-1")))
            .thenThrow(new KafkaException("Broker unavailable"));

        KafkaEventPublisher publisher = new KafkaEventPublisher(kafkaTemplate);

        assertDoesNotThrow(() -> publisher.publish("property.created", "property-1", Map.of("id", "property-1")));
    }

    @Test
    void returnsImmediatelyWhenKafkaFutureCompletesExceptionally() {
        KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
        CompletableFuture<?> failedFuture = CompletableFuture.failedFuture(new RuntimeException("Metadata timeout"));
        when(kafkaTemplate.send("property.created", "property-1", Map.of("id", "property-1")))
            .thenReturn((CompletableFuture) failedFuture);

        KafkaEventPublisher publisher = new KafkaEventPublisher(kafkaTemplate);

        assertDoesNotThrow(() -> publisher.publish("property.created", "property-1", Map.of("id", "property-1")));
    }
}
