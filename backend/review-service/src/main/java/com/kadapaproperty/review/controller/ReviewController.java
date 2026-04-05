package com.kadapaproperty.review.controller;

import com.kadapaproperty.review.entity.Review;
import com.kadapaproperty.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/v1/reviews") @RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<Review> submit(
            @RequestBody Map<String, Object> body,
            @RequestHeader("X-User-Id") String reviewerId,
            @RequestHeader(value = "X-User-Name", required = false) String reviewerName) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.submitReview(
            reviewerId,
            reviewerName,
            (String) body.get("targetType"),
            (String) body.get("targetId"),
            ((Number) body.get("rating")).intValue(),
            (String) body.getOrDefault("comment", "")
        ));
    }

    @GetMapping("/{targetType}/{targetId}")
    public ResponseEntity<List<Review>> getReviews(
            @PathVariable String targetType,
            @PathVariable String targetId) {
        return ResponseEntity.ok(reviewService.getReviews(targetType.toUpperCase(), targetId));
    }

    @GetMapping("/{targetType}/{targetId}/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @PathVariable String targetType,
            @PathVariable String targetId) {
        return ResponseEntity.ok(reviewService.getSummary(targetType.toUpperCase(), targetId));
    }

    @PatchMapping("/{id}/flag")
    public ResponseEntity<Void> flag(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        reviewService.flagReview(id, body.getOrDefault("reason", ""));
        return ResponseEntity.noContent().build();
    }
}
