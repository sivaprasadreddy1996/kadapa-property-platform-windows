package com.kadapaproperty.alert.controller;

import com.kadapaproperty.alert.dto.CreateAlertRequest;
import com.kadapaproperty.alert.dto.CreateWishlistRequest;
import com.kadapaproperty.alert.entity.*;
import com.kadapaproperty.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/v1") @RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    // ── Saved Search Alerts ────────────────────────────────────────────────

    @PostMapping("/alerts")
    public ResponseEntity<SavedSearch> createAlert(
            @RequestBody CreateAlertRequest body,
            @RequestHeader("X-User-Id") String buyerId,
            @RequestHeader(value = "X-User-Mobile", required = false) String mobile) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(alertService.createAlert(
                buyerId,
                mobile,
                body.getName(),
                body.getFilters() != null ? body.getFilters() : Map.of()
            ));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<SavedSearch>> myAlerts(@RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.ok(alertService.getBuyerAlerts(buyerId));
    }

    @DeleteMapping("/alerts/{id}")
    public ResponseEntity<Void> deleteAlert(@PathVariable String id,
                                             @RequestHeader("X-User-Id") String buyerId) {
        alertService.deleteAlert(id, buyerId);
        return ResponseEntity.noContent().build();
    }

    // ── Wishlist ───────────────────────────────────────────────────────────

    @PostMapping("/wishlist")
    public ResponseEntity<Wishlist> addToWishlist(
            @RequestBody CreateWishlistRequest body,
            @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alertService.addToWishlist(
            userId,
            body.getPropertyId(),
            body.getTitle(),
            body.getThumbnailUrl(),
            body.getMandal(),
            body.getPrice()
        ));
    }

    @DeleteMapping("/wishlist/{propertyId}")
    public ResponseEntity<Void> removeFromWishlist(
            @PathVariable String propertyId,
            @RequestHeader("X-User-Id") String userId) {
        alertService.removeFromWishlist(userId, propertyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/wishlist")
    public ResponseEntity<List<Wishlist>> getWishlist(@RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(alertService.getWishlist(userId));
    }

    @GetMapping("/wishlist/{propertyId}/check")
    public ResponseEntity<Map<String, Boolean>> checkWishlist(
            @PathVariable String propertyId,
            @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(Map.of("wishlisted", alertService.isWishlisted(userId, propertyId)));
    }
}
