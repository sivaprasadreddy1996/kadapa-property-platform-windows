package com.kadapaproperty.property.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "purchase_journeys",
    uniqueConstraints = @UniqueConstraint(columnNames = {"property_id", "buyer_id"})
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseJourney {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String propertyId;

    @Column(nullable = false)
    private String propertyTitle;

    private String propertyAddress;

    @Column(nullable = false)
    private String buyerId;

    private String buyerName;
    private String buyerMobile;

    @Column(nullable = false)
    private String agentId;

    private String agentName;
    private String agentMobile;
    private String enquiryId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal listingPrice;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal agreedPrice;

    @Builder.Default
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalPaid = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private PurchaseStage stage = PurchaseStage.DECISION;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private JourneyStatus status = JourneyStatus.ACTIVE;

    private String nextAction;
    private boolean notificationsEnabled = true;
    private LocalDate agreementTargetDate;
    private LocalDate registrationTargetDate;
    private LocalDateTime completedAt;

    @Column(columnDefinition = "TEXT")
    private String documentsJson;

    @Column(columnDefinition = "TEXT")
    private String legalTasksJson;

    @Column(columnDefinition = "TEXT")
    private String milestonesJson;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public enum PurchaseStage {
        DECISION, AGREEMENT, LEGAL_REVIEW, PAYMENT_PLAN, REGISTRATION, COMPLETED
    }

    public enum JourneyStatus {
        ACTIVE, COMPLETED, CANCELLED
    }
}
