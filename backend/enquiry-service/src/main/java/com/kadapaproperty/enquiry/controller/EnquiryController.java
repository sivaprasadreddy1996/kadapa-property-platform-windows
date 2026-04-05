package com.kadapaproperty.enquiry.controller;

import com.kadapaproperty.enquiry.dto.*;
import com.kadapaproperty.enquiry.entity.Enquiry;
import com.kadapaproperty.enquiry.service.EnquiryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/enquiries")
@RequiredArgsConstructor
public class EnquiryController {

    private final EnquiryService enquiryService;

    @PostMapping
    public ResponseEntity<Enquiry> create(
            @Valid @RequestBody CreateEnquiryRequest req,
            @RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enquiryService.createEnquiry(req, buyerId));
    }

    @GetMapping("/agent/mine")
    public ResponseEntity<List<Enquiry>> agentEnquiries(@RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(enquiryService.getAgentEnquiries(agentId));
    }

    @GetMapping("/agent/stats")
    public ResponseEntity<Map<String,Object>> agentStats(@RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(enquiryService.getAgentStats(agentId));
    }

    @GetMapping("/buyer/mine")
    public ResponseEntity<List<Enquiry>> buyerEnquiries(@RequestHeader("X-User-Id") String buyerId) {
        return ResponseEntity.ok(enquiryService.getBuyerEnquiries(buyerId));
    }

    @GetMapping("/property/{propertyId}")
    public ResponseEntity<List<Enquiry>> propertyEnquiries(
            @PathVariable String propertyId, @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(enquiryService.getPropertyEnquiries(propertyId, agentId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Enquiry> updateStatus(
            @PathVariable String id,
            @RequestBody UpdateStatusRequest req,
            @RequestHeader("X-User-Id") String agentId) {
        return ResponseEntity.ok(enquiryService.updateStatus(id, agentId, req));
    }
}
