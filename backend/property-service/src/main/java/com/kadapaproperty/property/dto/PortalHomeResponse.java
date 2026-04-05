package com.kadapaproperty.property.dto;

import com.kadapaproperty.property.entity.Property;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PortalHomeResponse {
    private PortalHomeSummaryResponse summary;
    private List<PropertyTypeCountResponse> categoryCounts;
    private List<LocalityInsightResponse> localityInsights;
    private List<Property> featuredListings;
    private List<Property> recentListings;
}
