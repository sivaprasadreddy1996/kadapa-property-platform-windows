package com.kadapaproperty.enquiry.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "enquiry",
       uniqueConstraints = @UniqueConstraint(columnNames = {"property_id","buyer_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Enquiry {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String propertyId;
    @Column(nullable = false) private String buyerId;
    @Column(nullable = false) private String agentId;

    private String buyerName;
    private String buyerMobile;
    private String propertyTitle;
    private String propertyAddress;
    private String sourcePage;
    private String intentType;

    @Column(columnDefinition = "TEXT") private String message;

    @Enumerated(EnumType.STRING)
    private EnquiryStatus status = EnquiryStatus.NEW;

    private String agentNotes;
    private int followUpCount = 0;
    private LocalDateTime lastFollowUpAt;
    private LocalDateTime closedAt;
    private String closeReason;

    @CreationTimestamp private LocalDateTime createdAt;
    @UpdateTimestamp  private LocalDateTime updatedAt;

    public enum EnquiryStatus {
        NEW, CONTACTED, VISIT_SCHEDULED, VISIT_DONE,
        NEGOTIATING, DEAL_CLOSED, NOT_INTERESTED, LOST
    }
}
