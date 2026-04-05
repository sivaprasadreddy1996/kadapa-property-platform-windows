package com.kadapaproperty.alert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.alert.entity.SavedSearch;
import com.kadapaproperty.alert.entity.Wishlist;
import com.kadapaproperty.alert.repository.SavedSearchRepository;
import com.kadapaproperty.alert.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final SavedSearchRepository savedSearchRepository;
    private final WishlistRepository wishlistRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public SavedSearch createAlert(String buyerId, String buyerMobile, String name, Map<String, Object> filters) {
        String filtersJson;
        try {
            filtersJson = objectMapper.writeValueAsString(filters);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filters");
        }

        return savedSearchRepository.save(SavedSearch.builder()
            .buyerId(buyerId)
            .buyerMobile(buyerMobile)
            .name(name != null ? name : buildAlertName(filters))
            .filtersJson(filtersJson)
            .notifySms(true)
            .notifyPush(true)
            .active(true)
            .build());
    }

    @Transactional
    public void deleteAlert(String alertId, String buyerId) {
        SavedSearch alert = savedSearchRepository.findById(alertId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alert not found"));
        if (!alert.getBuyerId().equals(buyerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this alert");
        }
        savedSearchRepository.delete(alert);
    }

    public List<SavedSearch> getBuyerAlerts(String buyerId) {
        return savedSearchRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId);
    }

    @KafkaListener(topics = "property.created", groupId = "alert-service")
    @Transactional
    public void onPropertyCreated(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String propertyId = (String) event.get("propertyId");
            String type = (String) event.getOrDefault("type", "");
            String mandal = (String) event.getOrDefault("mandal", "");
            Object priceObj = event.get("price");
            BigDecimal price = priceObj != null ? new BigDecimal(priceObj.toString()) : null;
            String title = (String) event.getOrDefault("title", "New property");

            List<SavedSearch> activeAlerts = savedSearchRepository.findByActive(true);
            int matched = 0;

            for (SavedSearch alert : activeAlerts) {
                if (matchesFilters(alert, type, mandal, price)) {
                    kafkaTemplate.send("alert.matched", alert.getId(), Map.of(
                        "alertId", alert.getId(),
                        "buyerId", alert.getBuyerId(),
                        "buyerMobile", alert.getBuyerMobile() != null ? alert.getBuyerMobile() : "",
                        "propertyId", propertyId,
                        "title", title,
                        "mandal", mandal,
                        "alertName", alert.getName()
                    ));
                    alert.setAlertsSentCount(alert.getAlertsSentCount() + 1);
                    alert.setLastAlertAt(LocalDateTime.now());
                    savedSearchRepository.save(alert);
                    matched++;
                }
            }

            if (matched > 0) {
                log.info("Property {} matched {} saved searches", propertyId, matched);
            }
        } catch (Exception e) {
            log.error("Error processing property.created for alerts: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "price.dropped", groupId = "alert-service")
    @Transactional
    public void onPriceDropped(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String propertyId = (String) event.get("propertyId");
            String title = (String) event.getOrDefault("title", "A property");
            Object newPrice = event.get("price");

            List<Wishlist> wishlistEntries = wishlistRepository.findByPropertyId(propertyId);
            for (Wishlist wishlist : wishlistEntries) {
                kafkaTemplate.send("price.drop.alert", wishlist.getId(), Map.of(
                    "userId", wishlist.getUserId(),
                    "propertyId", propertyId,
                    "title", title,
                    "newPrice", newPrice != null ? newPrice.toString() : "0"
                ));
            }
            log.info("Price drop alert sent to {} wishlist users for property {}", wishlistEntries.size(), propertyId);
        } catch (Exception e) {
            log.error("Error processing price.dropped: {}", e.getMessage());
        }
    }

    @Transactional
    public Wishlist addToWishlist(String userId, String propertyId, String title, String thumbnail, String mandal, BigDecimal price) {
        if (propertyId == null || propertyId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "propertyId is required");
        }
        if (wishlistRepository.existsByUserIdAndPropertyId(userId, propertyId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already in wishlist");
        }

        PropertySnapshot propertySnapshot = resolvePropertySnapshot(propertyId);

        Wishlist wishlist = wishlistRepository.save(Wishlist.builder()
            .userId(userId)
            .propertyId(propertyId)
            .propertyTitle(firstNonBlank(title, propertySnapshot.title()))
            .thumbnailUrl(firstNonBlank(thumbnail, propertySnapshot.thumbnailUrl()))
            .mandal(firstNonBlank(mandal, propertySnapshot.mandal()))
            .priceAtSave(price != null ? price : propertySnapshot.price())
            .build());

        jdbcTemplate.update(
            "UPDATE properties SET wishlist_count = COALESCE(wishlist_count, 0) + 1 WHERE id = ?",
            propertyId
        );
        return wishlist;
    }

    @Transactional
    public void removeFromWishlist(String userId, String propertyId) {
        wishlistRepository.findByUserIdAndPropertyId(userId, propertyId)
            .ifPresent(wishlist -> {
                wishlistRepository.delete(wishlist);
                jdbcTemplate.update(
                    "UPDATE properties SET wishlist_count = GREATEST(COALESCE(wishlist_count, 0) - 1, 0) WHERE id = ?",
                    propertyId
                );
            });
    }

    public List<Wishlist> getWishlist(String userId) {
        return wishlistRepository.findByUserIdOrderBySavedAtDesc(userId);
    }

    public boolean isWishlisted(String userId, String propertyId) {
        return wishlistRepository.existsByUserIdAndPropertyId(userId, propertyId);
    }

    @SuppressWarnings("unchecked")
    private boolean matchesFilters(SavedSearch alert, String type, String mandal, BigDecimal price) {
        try {
            Map<String, Object> filters = objectMapper.readValue(alert.getFiltersJson(), Map.class);

            String filterType = (String) filters.get("type");
            String filterMandal = (String) filters.get("mandal");
            Object filterMin = filters.get("minPrice");
            Object filterMax = filters.get("maxPrice");

            if (filterType != null && !filterType.isBlank() && !filterType.equalsIgnoreCase(type)) return false;
            if (filterMandal != null && !filterMandal.isBlank() && !filterMandal.equalsIgnoreCase(mandal)) return false;

            if (price != null) {
                if (filterMin != null && price.compareTo(new BigDecimal(filterMin.toString())) < 0) return false;
                if (filterMax != null && price.compareTo(new BigDecimal(filterMax.toString())) > 0) return false;
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String buildAlertName(Map<String, Object> filters) {
        StringBuilder builder = new StringBuilder();
        if (filters.containsKey("type")) builder.append(filters.get("type")).append(" ");
        if (filters.containsKey("mandal")) builder.append("in ").append(filters.get("mandal"));
        return builder.toString().trim().isEmpty() ? "My Search Alert" : builder.toString().trim();
    }

    private PropertySnapshot resolvePropertySnapshot(String propertyId) {
        List<PropertySnapshot> matches = jdbcTemplate.query("""
            SELECT id,
                   COALESCE(title, '') AS title,
                   COALESCE(thumbnail_url, '') AS thumbnail_url,
                   COALESCE(mandal, '') AS mandal,
                   price,
                   status
            FROM properties
            WHERE id = ?
        """, (rs, rowNum) -> new PropertySnapshot(
            rs.getString("id"),
            rs.getString("title"),
            rs.getString("thumbnail_url"),
            rs.getString("mandal"),
            rs.getBigDecimal("price"),
            rs.getString("status")
        ), propertyId);

        if (matches.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found: " + propertyId);
        }

        PropertySnapshot snapshot = matches.get(0);
        if (!"ACTIVE".equalsIgnoreCase(snapshot.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Wishlist is supported only for active properties");
        }
        return snapshot;
    }

    private String firstNonBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred.trim();
        }
        return fallback;
    }

    private record PropertySnapshot(
        String id,
        String title,
        String thumbnailUrl,
        String mandal,
        BigDecimal price,
        String status
    ) {}
}
