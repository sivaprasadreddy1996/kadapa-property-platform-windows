package com.kadapaproperty.property.dto;

import com.kadapaproperty.property.entity.Property;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PropertyPortalDetailResponse {
    private Property property;
    private List<String> mediaGallery;
    private List<String> amenities;
    private List<String> availableDocuments;
    private LocalityInsightResponse marketInsight;
    private List<Property> nearbyListings;
}
