package com.kadapaproperty.property.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class UpdatePropertyRequest {
    private String title;
    private String description;
    private BigDecimal price;
    private String status;
    private String amenities;
    private String mediaUrls;
    private String thumbnailUrl;
}
