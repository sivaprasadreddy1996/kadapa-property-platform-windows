package com.kadapaproperty.search.dto;
import lombok.Data;
@Data
public class SearchFilterRequest {
    private String query;
    private String type;
    private String mandal;
    private Double minPrice;
    private Double maxPrice;
    private Double lat;
    private Double lng;
    private Double radiusKm;
    private Integer minBedrooms;
    private Boolean verifiedOnly;
    private Integer page;
    private Integer size;
}
