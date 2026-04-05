package com.kadapaproperty.analytics.controller;

import com.kadapaproperty.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/v1/analytics") @RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/platform/kpis")
    public ResponseEntity<Map<String, Object>> kpis() {
        return ResponseEntity.ok(analyticsService.getPlatformKpis());
    }

    @GetMapping("/heatmap")
    public ResponseEntity<List<Map<String, Object>>> heatmap() {
        return ResponseEntity.ok(analyticsService.getDemandHeatmap());
    }

    @GetMapping("/price-trend")
    public ResponseEntity<List<Map<String, Object>>> priceTrend(
            @RequestParam String mandal,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(analyticsService.getPriceTrend(mandal, type));
    }

    @GetMapping("/listing/{propertyId}/stats")
    public ResponseEntity<Map<String, Object>> listingStats(@PathVariable String propertyId) {
        return ResponseEntity.ok(analyticsService.getListingStats(propertyId));
    }

    @GetMapping("/agent/{agentId}/stats")
    public ResponseEntity<Map<String, Object>> agentStats(
            @PathVariable String agentId,
            @RequestHeader("X-User-Id") String requesterId,
            @RequestHeader("X-User-Role") String role) {
        if (!agentId.equals(requesterId) && !role.equals("ADMIN"))
            return ResponseEntity.status(403).build();
        return ResponseEntity.ok(analyticsService.getAgentStats(agentId));
    }

    @GetMapping("/area-price-index")
    public ResponseEntity<List<Map<String, Object>>> areaPriceIndex() {
        return ResponseEntity.ok(analyticsService.getAreaPriceIndex());
    }
}
