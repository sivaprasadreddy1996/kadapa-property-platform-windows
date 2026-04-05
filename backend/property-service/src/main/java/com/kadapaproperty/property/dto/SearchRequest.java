package com.kadapaproperty.property.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SearchRequest {
    private String query;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String type;
    private String mandal;
    private String district;
    private Boolean verifiedOnly;
    private Boolean featuredOnly;
    private Boolean furnishedOnly;
    private Integer minBedrooms;
    private String sortBy;
    private Integer page;
    private Integer size;
}
