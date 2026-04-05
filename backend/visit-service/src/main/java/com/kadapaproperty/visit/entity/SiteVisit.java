package com.kadapaproperty.visit.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "site_visit")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SiteVisit {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String enquiryId;
    @Column(nullable = false) private String propertyId;
    @Column(nullable = false) private String buyerId;
    @Column(nullable = false) private String agentId;

    private String buyerName;
    private String buyerMobile;
    private String propertyTitle;
    private String propertyAddress;
    private String agentName;
    private String agentMobile;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    private int durationMinutes = 30;

    @Enumerated(EnumType.STRING)
    private VisitStatus status = VisitStatus.SCHEDULED;

    private String agentNotes;
    private String buyerFeedback;
    private Integer buyerRating;      // 1-5 after visit
    private String cancellationReason;

    private boolean reminderSent1h  = false;
    private boolean reminderSent24h = false;

    @CreationTimestamp private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public enum VisitStatus { SCHEDULED, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW }
}
