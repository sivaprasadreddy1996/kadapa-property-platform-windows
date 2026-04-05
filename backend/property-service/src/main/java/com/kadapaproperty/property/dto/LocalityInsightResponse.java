package com.kadapaproperty.property.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocalityInsightResponse {
    private String mandal;
    private String district;
    private long activeListings;
    private long featuredListings;
    private Double averagePrice;
    private Double averagePricePerSqyd;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
}
