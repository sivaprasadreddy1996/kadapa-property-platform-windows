package com.kadapaproperty.property.controller;

import com.kadapaproperty.property.dto.*;
import com.kadapaproperty.property.entity.Property;
import com.kadapaproperty.property.service.PropertyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    @PostMapping
    public ResponseEntity<Property> create(
            @Valid @RequestBody CreatePropertyRequest req,
            @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(propertyService.createProperty(req, agentId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Property> getById(@PathVariable String id) {
        return ResponseEntity.ok(propertyService.getPropertyById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Property> update(
            @PathVariable String id,
            @RequestBody UpdatePropertyRequest req,
            @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(propertyService.updateProperty(id, req, agentId));
    }

    @PatchMapping("/{id}/sold")
    public ResponseEntity<Property> markSold(
            @PathVariable String id,
            @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(propertyService.markAsSold(id, agentId));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Property>> search(
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) String minPrice,
            @RequestParam(required = false) String maxPrice,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String mandal,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Boolean verifiedOnly,
            @RequestParam(required = false) Boolean featuredOnly,
            @RequestParam(required = false) Boolean furnishedOnly,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        SearchRequest req = new SearchRequest();
        req.setQuery(query);
        req.setMinPrice(minPrice != null ? new java.math.BigDecimal(minPrice) : null);
        req.setMaxPrice(maxPrice != null ? new java.math.BigDecimal(maxPrice) : null);
        req.setType(type);
        req.setMandal(mandal);
        req.setDistrict(district);
        req.setVerifiedOnly(verifiedOnly);
        req.setFeaturedOnly(featuredOnly);
        req.setFurnishedOnly(furnishedOnly);
        req.setMinBedrooms(minBedrooms);
        req.setSortBy(sortBy);
        req.setPage(page);
        req.setSize(size);

        return ResponseEntity.ok(propertyService.searchProperties(req));
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<Property>> nearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5") double radiusKm) {
        return ResponseEntity.ok(propertyService.searchByRadius(lat, lng, radiusKm));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<Property>> featured() {
        return ResponseEntity.ok(propertyService.getFeaturedProperties());
    }

    @GetMapping("/portal/home")
    public ResponseEntity<PortalHomeResponse> portalHome(
            @RequestParam(defaultValue = "6") Integer featuredLimit,
            @RequestParam(defaultValue = "8") Integer recentLimit,
            @RequestParam(defaultValue = "6") Integer localityLimit) {
        return ResponseEntity.ok(propertyService.getPortalHome(featuredLimit, recentLimit, localityLimit));
    }

    @GetMapping("/portal/localities")
    public ResponseEntity<List<LocalityInsightResponse>> localityInsights(
            @RequestParam(defaultValue = "6") Integer limit) {
        return ResponseEntity.ok(propertyService.getLocalityInsights(limit));
    }

    @GetMapping("/{id}/portal")
    public ResponseEntity<PropertyPortalDetailResponse> portalDetail(
            @PathVariable String id,
            @RequestParam(defaultValue = "4") Integer nearbyLimit) {
        return ResponseEntity.ok(propertyService.getPortalPropertyDetail(id, nearbyLimit));
    }

    @GetMapping("/agent/my-listings")
    public ResponseEntity<List<Property>> myListings(
            @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(propertyService.getAgentListings(agentId));
    }
}
