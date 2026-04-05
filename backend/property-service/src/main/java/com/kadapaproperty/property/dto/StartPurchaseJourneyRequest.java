package com.kadapaproperty.property.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class StartPurchaseJourneyRequest {
    private String enquiryId;
    private BigDecimal agreedPrice;
    private LocalDate agreementTargetDate;
    private LocalDate registrationTargetDate;
    private Boolean notificationsEnabled;
    private String nextAction;
}
