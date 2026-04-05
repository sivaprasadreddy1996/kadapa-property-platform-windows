package com.kadapaproperty.review.service;

import com.kadapaproperty.review.entity.Review;
import com.kadapaproperty.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service @RequiredArgsConstructor @Slf4j
public class ReviewService {

    private final ReviewRepository reviewRepository;

    @Transactional
    public Review submitReview(String reviewerId, String reviewerName,
                                String targetType, String targetId,
                                int rating, String comment) {
        // One review per user per target
        reviewRepository.findByReviewerIdAndTargetTypeAndTargetId(
            reviewerId, Review.TargetType.valueOf(targetType), targetId)
            .ifPresent(r -> { throw new RuntimeException("You have already reviewed this."); });

        Review review = reviewRepository.save(Review.builder()
            .reviewerId(reviewerId)
            .reviewerName(reviewerName)
            .targetType(Review.TargetType.valueOf(targetType))
            .targetId(targetId)
            .rating(rating)
            .comment(comment)
            .build());

        log.info("Review submitted: {} rating:{} for {}/{}", review.getId(), rating, targetType, targetId);
        return review;
    }

    @Transactional(readOnly = true)
    public List<Review> getReviews(String targetType, String targetId) {
        return reviewRepository.findByTargetTypeAndTargetIdAndFlaggedFalseOrderByCreatedAtDesc(
            Review.TargetType.valueOf(targetType), targetId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(String targetType, String targetId) {
        Review.TargetType type = Review.TargetType.valueOf(targetType);
        Double avg   = reviewRepository.getAvgRating(type, targetId);
        Long count   = reviewRepository.getReviewCount(type, targetId);
        return Map.of(
            "averageRating", avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0,
            "totalReviews",  count != null ? count : 0L
        );
    }

    @Transactional
    public void flagReview(String reviewId, String reason) {
        reviewRepository.findById(reviewId).ifPresent(r -> {
            r.setFlagged(true);
            r.setFlagReason(reason);
            reviewRepository.save(r);
        });
    }
}
