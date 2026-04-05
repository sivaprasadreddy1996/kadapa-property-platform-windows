package com.kadapaproperty.search.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.search.entity.PropertyDocument;
import com.kadapaproperty.search.service.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Component @RequiredArgsConstructor @Slf4j
public class PropertyIndexConsumer {

    private final SearchService searchService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "property.created", groupId = "search-service")
    public void onPropertyCreated(String payload) {
        indexFromPayload(payload);
    }

    @KafkaListener(topics = "property.updated", groupId = "search-service")
    public void onPropertyUpdated(String payload) {
        indexFromPayload(payload);
    }

    @KafkaListener(topics = "property.sold", groupId = "search-service")
    public void onPropertySold(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String propertyId = (String) event.get("propertyId");
            // Fetch current doc and update status
            searchService.removeFromIndex(propertyId);
            log.info("Removed sold property from index: {}", propertyId);
        } catch (Exception e) {
            log.error("Error processing property.sold: {}", e.getMessage());
        }
    }

    private void indexFromPayload(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);

            PropertyDocument doc = PropertyDocument.builder()
                .id((String) event.get("propertyId"))
                .title((String) event.getOrDefault("title", ""))
                .type((String) event.getOrDefault("type", ""))
                .status("ACTIVE")
                .mandal((String) event.getOrDefault("mandal", ""))
                .area((String) event.getOrDefault("area", ""))
                .district((String) event.getOrDefault("district", "YSR Kadapa"))
                .address((String) event.getOrDefault("address", ""))
                .landmark((String) event.getOrDefault("landmark", ""))
                .agentId((String) event.getOrDefault("agentId", ""))
                .thumbnailUrl((String) event.getOrDefault("thumbnailUrl", ""))
                .featured(Boolean.TRUE.equals(event.get("featured")))
                .verified(Boolean.TRUE.equals(event.get("verified")))
                .createdAt(LocalDateTime.now())
                .build();

            // Price
            Object priceObj = event.get("price");
            if (priceObj != null) doc.setPrice(new BigDecimal(priceObj.toString()));

            // Area
            Object areaObj = event.get("areaSqyd");
            if (areaObj != null) doc.setAreaSqyd(new BigDecimal(areaObj.toString()));

            // Geo location
            Object latObj = event.get("latitude");
            Object lngObj = event.get("longitude");
            if (latObj != null && lngObj != null) {
                doc.setLocation(new PropertyDocument.GeoPoint(
                    Double.parseDouble(latObj.toString()),
                    Double.parseDouble(lngObj.toString())
                ));
            }

            // Bedrooms
            Object bedsObj = event.get("bedrooms");
            if (bedsObj != null) doc.setBedrooms(Integer.parseInt(bedsObj.toString()));

            searchService.indexProperty(doc);

        } catch (Exception e) {
            log.error("Error indexing property: {}", e.getMessage());
        }
    }
}
