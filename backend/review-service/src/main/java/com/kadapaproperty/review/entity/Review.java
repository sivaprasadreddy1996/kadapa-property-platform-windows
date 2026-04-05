package com.kadapaproperty.review.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "review",
    uniqueConstraints = @UniqueConstraint(columnNames = {"reviewer_id","target_type","target_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String reviewerId;
    private String reviewerName;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private TargetType targetType;

    @Column(nullable = false) private String targetId;

    @Min(1) @Max(5) @Column(nullable = false)
    private int rating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    private boolean verified = false;   // only buyers who did an actual visit
    private boolean flagged  = false;   // admin flagged for abuse
    private String flagReason;

    @CreationTimestamp private LocalDateTime createdAt;

    public enum TargetType { AGENT, PROPERTY }
}
