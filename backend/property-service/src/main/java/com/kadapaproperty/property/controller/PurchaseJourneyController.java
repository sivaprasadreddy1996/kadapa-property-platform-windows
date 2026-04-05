package com.kadapaproperty.property.controller;

import com.kadapaproperty.property.dto.FeatureFlagsResponse;
import com.kadapaproperty.property.dto.PurchaseJourneyResponse;
import com.kadapaproperty.property.dto.StartPurchaseJourneyRequest;
import com.kadapaproperty.property.dto.UpdatePurchaseJourneyItemRequest;
import com.kadapaproperty.property.dto.UpdatePurchaseJourneyRequest;
import com.kadapaproperty.property.service.PurchaseJourneyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/properties")
@RequiredArgsConstructor
public class PurchaseJourneyController {

    private final PurchaseJourneyService purchaseJourneyService;

    @GetMapping("/features")
    public ResponseEntity<FeatureFlagsResponse> featureFlags() {
        return ResponseEntity.ok(purchaseJourneyService.getFeatureFlags());
    }

    @GetMapping("/purchase-journeys/mine")
    public ResponseEntity<List<PurchaseJourneyResponse>> getMyJourneys(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(purchaseJourneyService.getJourneysForActor(userId, userRole));
    }

    @GetMapping("/purchase-journeys/{journeyId}")
    public ResponseEntity<PurchaseJourneyResponse> getJourneyById(
            @PathVariable String journeyId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(purchaseJourneyService.getJourneyById(journeyId, userId, userRole));
    }

    @GetMapping("/{propertyId}/purchase-journey")
    public ResponseEntity<PurchaseJourneyResponse> getJourney(
            @PathVariable String propertyId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(purchaseJourneyService.getJourneyForProperty(propertyId, userId, userRole));
    }

    @PostMapping("/{propertyId}/purchase-journey")
    public ResponseEntity<PurchaseJourneyResponse> startJourney(
            @PathVariable String propertyId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody(required = false) StartPurchaseJourneyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(purchaseJourneyService.startJourney(
                propertyId,
                userId,
                userRole,
                req != null ? req : new StartPurchaseJourneyRequest()
            ));
    }

    @PatchMapping("/purchase-journeys/{journeyId}")
    public ResponseEntity<PurchaseJourneyResponse> updateJourney(
            @PathVariable String journeyId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody UpdatePurchaseJourneyRequest req) {
        return ResponseEntity.ok(purchaseJourneyService.updateJourney(journeyId, userId, userRole, req));
    }

    @PatchMapping("/purchase-journeys/{journeyId}/documents/{documentKey}")
    public ResponseEntity<PurchaseJourneyResponse> updateDocument(
            @PathVariable String journeyId,
            @PathVariable String documentKey,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody UpdatePurchaseJourneyItemRequest req) {
        return ResponseEntity.ok(purchaseJourneyService.updateDocumentStatus(journeyId, userId, userRole, documentKey, req));
    }

    @PatchMapping("/purchase-journeys/{journeyId}/legal/{taskKey}")
    public ResponseEntity<PurchaseJourneyResponse> updateLegalTask(
            @PathVariable String journeyId,
            @PathVariable String taskKey,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody UpdatePurchaseJourneyItemRequest req) {
        return ResponseEntity.ok(purchaseJourneyService.updateLegalTaskStatus(journeyId, userId, userRole, taskKey, req));
    }

    @PatchMapping("/purchase-journeys/{journeyId}/milestones/{milestoneKey}")
    public ResponseEntity<PurchaseJourneyResponse> updateMilestone(
            @PathVariable String journeyId,
            @PathVariable String milestoneKey,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestBody UpdatePurchaseJourneyItemRequest req) {
        return ResponseEntity.ok(purchaseJourneyService.updateMilestoneStatus(journeyId, userId, userRole, milestoneKey, req));
    }

    @PostMapping("/purchase-journeys/{journeyId}/milestones/{milestoneKey}/reminder")
    public ResponseEntity<PurchaseJourneyResponse> sendReminder(
            @PathVariable String journeyId,
            @PathVariable String milestoneKey,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(purchaseJourneyService.sendMilestoneReminder(journeyId, userId, userRole, milestoneKey));
    }

    @PostMapping("/purchase-journeys/{journeyId}/complete")
    public ResponseEntity<PurchaseJourneyResponse> completeJourney(
            @PathVariable String journeyId,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(purchaseJourneyService.completeJourney(journeyId, userId, userRole));
    }
}
