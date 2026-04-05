package com.kadapaproperty.property.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PortalHomeSummaryResponse {
    private long activeListings;
    private long featuredListings;
    private long verifiedListings;
    private long activeMandals;
}
