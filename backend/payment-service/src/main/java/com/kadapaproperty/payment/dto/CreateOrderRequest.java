package com.kadapaproperty.payment.dto;
import lombok.*;
import java.math.BigDecimal;

@Data public class CreateOrderRequest {
    private String type;        // FEATURED_LISTING | AGENT_SUBSCRIPTION | VALUATION_REPORT
    private String propertyId;
    private String planName;    // SILVER | GOLD | PLATINUM
    private String description;
}

// ─────────────────────────────────────────────────────────────────
