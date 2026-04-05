package com.kadapaproperty.property.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseJourneyResponse {
    private String id;
    private String propertyId;
    private String propertyTitle;
    private String propertyAddress;
    private String buyerId;
    private String buyerName;
    private String buyerMobile;
    private String agentId;
    private String agentName;
    private String agentMobile;
    private String enquiryId;
    private String stage;
    private String status;
    private BigDecimal listingPrice;
    private BigDecimal agreedPrice;
    private BigDecimal totalPaid;
    private String nextAction;
    private boolean notificationsEnabled;
    private LocalDate agreementTargetDate;
    private LocalDate registrationTargetDate;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<PurchaseJourneyChecklistItem> documents;
    private List<PurchaseJourneyChecklistItem> legalTasks;
    private List<PurchaseJourneyMilestoneItem> milestones;
}
