package com.kadapaproperty.property.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.property.dto.*;
import com.kadapaproperty.property.entity.Property;
import com.kadapaproperty.property.event.PropertyEvent;
import com.kadapaproperty.property.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final ObjectMapper objectMapper;

    @Transactional
    public Property createProperty(CreatePropertyRequest req, String agentId) {
        Property property = Property.builder()
            .title(req.getTitle())
            .description(req.getDescription())
            .type(parsePropertyType(req.getType()))
            .price(req.getPrice())
            .areaSqyd(req.getAreaSqyd())
            .pricePerSqyd(req.getAreaSqyd() != null && req.getAreaSqyd().compareTo(BigDecimal.ZERO) > 0
                ? req.getPrice().divide(req.getAreaSqyd(), 2, java.math.RoundingMode.HALF_UP) : null)
            .latitude(req.getLatitude())
            .longitude(req.getLongitude())
            .address(req.getAddress())
            .landmark(req.getLandmark())
            .area(req.getArea())
            .mandal(req.getMandal())
            .district(req.getDistrict() != null ? req.getDistrict() : "YSR Kadapa")
            .pincode(req.getPincode())
            .agentId(agentId)
            .sellerId(req.getSellerId())
            .reraNumber(req.getReraNumber())
            .dharaniPattaNumber(req.getDharaniPattaNumber())
            .amenities(req.getAmenities())
            .mediaUrls(req.getMediaUrls())
            .thumbnailUrl(req.getThumbnailUrl())
            .bedrooms(req.getBedrooms())
            .bathrooms(req.getBathrooms())
            .isFurnished(req.isFurnished())
            .facingDirection(req.getFacingDirection())
            .status(Property.PropertyStatus.PENDING_REVIEW)
            .build();

        Property saved = propertyRepository.save(property);

        kafkaEventPublisher.publish("property.created", saved.getId(),
            PropertyEvent.builder()
                .eventType("PROPERTY_CREATED")
                .propertyId(saved.getId())
                .agentId(agentId)
                .title(saved.getTitle())
                .mandal(saved.getMandal())
                .type(saved.getType().name())
                .price(saved.getPrice())
                .latitude(saved.getLatitude())
                .longitude(saved.getLongitude())
                .build());

        log.info("Property created: {} by agent: {}", saved.getId(), agentId);
        return saved;
    }

    @Transactional
    public Property updateProperty(String id, UpdatePropertyRequest req, String agentId) {
        Property property = getPropertyByIdOrThrow(id);

        if (!property.getAgentId().equals(agentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }

        BigDecimal oldPrice = property.getPrice();

        if (req.getTitle() != null) property.setTitle(req.getTitle());
        if (req.getDescription() != null) property.setDescription(req.getDescription());
        if (req.getPrice() != null) {
            property.setPrice(req.getPrice());
            if (property.getAreaSqyd() != null) {
                property.setPricePerSqyd(req.getPrice().divide(property.getAreaSqyd(), 2, java.math.RoundingMode.HALF_UP));
            }
        }
        if (req.getAmenities() != null) property.setAmenities(req.getAmenities());
        if (req.getMediaUrls() != null) property.setMediaUrls(req.getMediaUrls());
        if (req.getThumbnailUrl() != null) property.setThumbnailUrl(req.getThumbnailUrl());
        if (req.getStatus() != null) property.setStatus(parsePropertyStatus(req.getStatus()));

        Property updated = propertyRepository.save(property);

        if (req.getPrice() != null && req.getPrice().compareTo(oldPrice) < 0) {
            kafkaEventPublisher.publish("price.dropped", updated.getId(),
                PropertyEvent.builder()
                    .eventType("PRICE_DROPPED")
                    .propertyId(updated.getId())
                    .title(updated.getTitle())
                    .price(updated.getPrice())
                    .build());
        }

        kafkaEventPublisher.publish("property.updated", updated.getId(),
            PropertyEvent.builder()
                .eventType("PROPERTY_UPDATED")
                .propertyId(updated.getId())
                .agentId(agentId)
                .build());

        return updated;
    }

    @Transactional
    public Property markAsSold(String id, String agentId) {
        Property property = getPropertyByIdOrThrow(id);
        if (!property.getAgentId().equals(agentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this listing");
        }
        property.setStatus(Property.PropertyStatus.SOLD);
        Property saved = propertyRepository.save(property);

        kafkaEventPublisher.publish("property.sold", saved.getId(),
            PropertyEvent.builder().eventType("PROPERTY_SOLD").propertyId(saved.getId()).agentId(agentId).build());

        return saved;
    }

    @Transactional
    public Property getPropertyById(String id) {
        Property property = getPropertyByIdOrThrow(id);
        propertyRepository.incrementViews(id);
        return property;
    }

    @Transactional(readOnly = true)
    public Page<Property> searchProperties(SearchRequest req) {
        Sort sort = resolveSort(req.getSortBy());
        Pageable pageable = PageRequest.of(
            req.getPage() != null ? req.getPage() : 0,
            req.getSize() != null ? req.getSize() : 20,
            sort
        );
        return propertyRepository.findAll(buildSearchSpecification(req), pageable);
    }

    @Transactional(readOnly = true)
    public List<Property> searchByRadius(double lat, double lng, double radiusKm) {
        return propertyRepository.findWithinRadius(lat, lng, radiusKm, 50);
    }

    @Transactional(readOnly = true)
    public List<Property> getAgentListings(String agentId) {
        return propertyRepository.findByAgentId(agentId);
    }

    @Transactional(readOnly = true)
    public List<Property> getFeaturedProperties() {
        return propertyRepository.findFeaturedProperties(PageRequest.of(0, 10));
    }

    @Transactional(readOnly = true)
    public PortalHomeResponse getPortalHome(Integer featuredLimit, Integer recentLimit, Integer localityLimit) {
        int safeFeaturedLimit = featuredLimit != null && featuredLimit > 0 ? Math.min(featuredLimit, 12) : 6;
        int safeRecentLimit = recentLimit != null && recentLimit > 0 ? Math.min(recentLimit, 16) : 8;
        int safeLocalityLimit = localityLimit != null && localityLimit > 0 ? Math.min(localityLimit, 12) : 6;

        return PortalHomeResponse.builder()
            .summary(PortalHomeSummaryResponse.builder()
                .activeListings(propertyRepository.countByStatus(Property.PropertyStatus.ACTIVE))
                .featuredListings(propertyRepository.countByStatusAndFeaturedTrue(Property.PropertyStatus.ACTIVE))
                .verifiedListings(propertyRepository.countByStatusAndVerifiedTrue(Property.PropertyStatus.ACTIVE))
                .activeMandals(propertyRepository.countDistinctMandalsByStatus(Property.PropertyStatus.ACTIVE))
                .build())
            .categoryCounts(propertyRepository.countActiveListingsByType())
            .localityInsights(propertyRepository.findLocalityInsights(PageRequest.of(0, safeLocalityLimit)))
            .featuredListings(propertyRepository.findFeaturedProperties(PageRequest.of(0, safeFeaturedLimit)))
            .recentListings(propertyRepository.findByStatus(
                Property.PropertyStatus.ACTIVE,
                PageRequest.of(0, safeRecentLimit, Sort.by(Sort.Direction.DESC, "createdAt"))
            ).getContent())
            .build();
    }

    @Transactional(readOnly = true)
    public List<LocalityInsightResponse> getLocalityInsights(Integer limit) {
        int safeLimit = limit != null && limit > 0 ? Math.min(limit, 20) : 6;
        return propertyRepository.findLocalityInsights(PageRequest.of(0, safeLimit));
    }

    @Transactional(readOnly = true)
    public PropertyPortalDetailResponse getPortalPropertyDetail(String id, Integer nearbyLimit) {
        Property property = getPropertyByIdOrThrow(id);
        int safeNearbyLimit = nearbyLimit != null && nearbyLimit > 0 ? Math.min(nearbyLimit, 12) : 4;

        List<Property> nearbyListings = propertyRepository.findWithinRadius(
                property.getLatitude(),
                property.getLongitude(),
                8,
                safeNearbyLimit + 1
            ).stream()
            .filter(candidate -> !candidate.getId().equals(property.getId()))
            .limit(safeNearbyLimit)
            .toList();

        return PropertyPortalDetailResponse.builder()
            .property(property)
            .mediaGallery(parseMediaGallery(property))
            .amenities(parseAmenities(property.getAmenities()))
            .availableDocuments(resolveDocumentTags(property))
            .marketInsight(propertyRepository.summarizeActiveLocality(property.getMandal()).orElse(null))
            .nearbyListings(nearbyListings)
            .build();
    }

    private Property getPropertyByIdOrThrow(String id) {
        return propertyRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found: " + id));
    }

    private Specification<Property> buildSearchSpecification(SearchRequest req) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), Property.PropertyStatus.ACTIVE));

            if (req.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), req.getMinPrice()));
            }
            if (req.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), req.getMaxPrice()));
            }
            if (req.getType() != null && !req.getType().isBlank()) {
                predicates.add(cb.equal(root.get("type"), parsePropertyType(req.getType())));
            }
            if (req.getMandal() != null && !req.getMandal().isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("mandal")), req.getMandal().trim().toLowerCase(Locale.ROOT)));
            }
            if (req.getDistrict() != null && !req.getDistrict().isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("district")), req.getDistrict().trim().toLowerCase(Locale.ROOT)));
            }
            if (Boolean.TRUE.equals(req.getVerifiedOnly())) {
                predicates.add(cb.isTrue(root.get("verified")));
            }
            if (Boolean.TRUE.equals(req.getFeaturedOnly())) {
                predicates.add(cb.isTrue(root.get("featured")));
            }
            if (Boolean.TRUE.equals(req.getFurnishedOnly())) {
                predicates.add(cb.isTrue(root.get("isFurnished")));
            }
            if (req.getMinBedrooms() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("bedrooms"), req.getMinBedrooms()));
            }
            if (req.getQuery() != null && !req.getQuery().isBlank()) {
                String likePattern = "%" + req.getQuery().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), likePattern),
                    cb.like(cb.lower(root.get("description")), likePattern),
                    cb.like(cb.lower(root.get("area")), likePattern),
                    cb.like(cb.lower(root.get("mandal")), likePattern),
                    cb.like(cb.lower(root.get("landmark")), likePattern),
                    cb.like(cb.lower(root.get("address")), likePattern)
                ));
            }

            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("createdAt"));
        }

        return switch (sortBy.trim().toUpperCase(Locale.ROOT)) {
            case "PRICE_LOW_TO_HIGH" -> Sort.by(
                Sort.Order.desc("featured"),
                Sort.Order.asc("price"),
                Sort.Order.desc("createdAt")
            );
            case "PRICE_HIGH_TO_LOW" -> Sort.by(
                Sort.Order.desc("featured"),
                Sort.Order.desc("price"),
                Sort.Order.desc("createdAt")
            );
            case "MOST_VIEWED" -> Sort.by(
                Sort.Order.desc("featured"),
                Sort.Order.desc("viewsCount"),
                Sort.Order.desc("createdAt")
            );
            default -> Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("createdAt"));
        };
    }

    private Property.PropertyType parsePropertyType(String type) {
        try {
            return Property.PropertyType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid property type: " + type);
        }
    }

    private Property.PropertyStatus parsePropertyStatus(String status) {
        try {
            return Property.PropertyStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid property status: " + status);
        }
    }

    private List<String> parseAmenities(String amenities) {
        if (amenities == null || amenities.isBlank()) {
            return List.of();
        }
        return List.of(amenities.split("[,\\n|]")).stream()
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .distinct()
            .toList();
    }

    private List<String> parseMediaGallery(Property property) {
        Set<String> media = new LinkedHashSet<>();

        if (property.getThumbnailUrl() != null && !property.getThumbnailUrl().isBlank()) {
            media.add(property.getThumbnailUrl().trim());
        }

        if (property.getMediaUrls() == null || property.getMediaUrls().isBlank()) {
            return List.copyOf(media);
        }

        try {
            List<String> parsed = objectMapper.readValue(property.getMediaUrls(), new TypeReference<List<String>>() {});
            parsed.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .forEach(media::add);
        } catch (JsonProcessingException ex) {
            List.of(property.getMediaUrls().split("[,\\n]")).stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .forEach(media::add);
        }

        return List.copyOf(media);
    }

    private List<String> resolveDocumentTags(Property property) {
        List<String> tags = new ArrayList<>();
        if (property.getReraNumber() != null && !property.getReraNumber().isBlank()) {
            tags.add("RERA");
        }
        if (property.getDharaniPattaNumber() != null && !property.getDharaniPattaNumber().isBlank()) {
            tags.add("Dharani Patta");
        }
        if (property.isVerified()) {
            tags.add("Verified Listing");
        }
        return tags;
    }
}
