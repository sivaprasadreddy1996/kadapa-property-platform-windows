package com.kadapaproperty.property.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.property.dto.CreatePropertyRequest;
import com.kadapaproperty.property.entity.Property;
import com.kadapaproperty.property.repository.PropertyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PropertyServiceTest {

    @Test
    void createPropertyNormalizesLowercaseType() {
        PropertyRepository propertyRepository = mock(PropertyRepository.class);
        KafkaEventPublisher kafkaEventPublisher = mock(KafkaEventPublisher.class);
        PropertyService service = new PropertyService(propertyRepository, kafkaEventPublisher, new ObjectMapper());

        when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
            Property saved = invocation.getArgument(0);
            saved.setId("property-1");
            return saved;
        });

        Property saved = service.createProperty(createRequest("plot"), "agent-1");

        assertEquals(Property.PropertyType.PLOT, saved.getType());
        verify(propertyRepository).save(any(Property.class));
        verify(kafkaEventPublisher).publish(any(), any(), any());
    }

    @Test
    void createPropertyRejectsUnsupportedTypeWithBadRequest() {
        PropertyRepository propertyRepository = mock(PropertyRepository.class);
        KafkaEventPublisher kafkaEventPublisher = mock(KafkaEventPublisher.class);
        PropertyService service = new PropertyService(propertyRepository, kafkaEventPublisher, new ObjectMapper());

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.createProperty(createRequest("castle"), "agent-1")
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    private CreatePropertyRequest createRequest(String type) {
        CreatePropertyRequest request = new CreatePropertyRequest();
        request.setTitle("Test property");
        request.setDescription("Test");
        request.setType(type);
        request.setPrice(new BigDecimal("2500000"));
        request.setAreaSqyd(new BigDecimal("200"));
        request.setLatitude(14.4674);
        request.setLongitude(78.8241);
        request.setAddress("Plot No. 45");
        request.setArea("Gandhinagar");
        request.setMandal("Kadapa");
        return request;
    }
}
