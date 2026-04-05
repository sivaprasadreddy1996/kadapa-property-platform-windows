package com.kadapaproperty.visit.controller;

import com.kadapaproperty.visit.dto.*;
import com.kadapaproperty.visit.entity.SiteVisit;
import com.kadapaproperty.visit.service.VisitService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/visits") @RequiredArgsConstructor
public class VisitController {

    private final VisitService visitService;

    @PostMapping
    public ResponseEntity<SiteVisit> schedule(
            @RequestBody ScheduleVisitRequest req,
            @RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(visitService.scheduleVisit(req, buyerId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<SiteVisit> updateStatus(
            @PathVariable String id,
            @RequestBody UpdateVisitRequest req,
            @RequestHeader("X-User-Id") String actorId) {
        return ResponseEntity.ok(visitService.updateStatus(id, actorId, req));
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<SiteVisit> feedback(
            @PathVariable String id,
            @RequestBody FeedbackRequest req,
            @RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.ok(visitService.submitFeedback(id, buyerId, req));
    }

    @GetMapping("/agent/mine")
    public ResponseEntity<List<SiteVisit>> agentVisits(@RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(visitService.getAgentVisits(agentId));
    }

    @GetMapping("/buyer/mine")
    public ResponseEntity<List<SiteVisit>> buyerVisits(@RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.ok(visitService.getBuyerVisits(buyerId));
    }

    @GetMapping("/property/{propertyId}/availability")
    public ResponseEntity<VisitAvailabilityResponse> availability(
            @PathVariable String propertyId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        return ResponseEntity.ok(visitService.getAvailability(propertyId, from, to));
    }
}
