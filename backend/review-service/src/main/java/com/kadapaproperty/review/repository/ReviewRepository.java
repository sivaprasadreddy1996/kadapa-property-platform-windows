package com.kadapaproperty.review.repository;

import com.kadapaproperty.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, String> {
    List<Review> findByTargetTypeAndTargetIdAndFlaggedFalseOrderByCreatedAtDesc(
        Review.TargetType type, String targetId);
    Optional<Review> findByReviewerIdAndTargetTypeAndTargetId(
        String reviewerId, Review.TargetType type, String targetId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.targetType=:type AND r.targetId=:id AND r.flagged=false")
    Double getAvgRating(@Param("type") Review.TargetType type, @Param("id") String id);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.targetType=:type AND r.targetId=:id AND r.flagged=false")
    Long getReviewCount(@Param("type") Review.TargetType type, @Param("id") String id);
}
