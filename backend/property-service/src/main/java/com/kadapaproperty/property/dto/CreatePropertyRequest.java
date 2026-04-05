package com.kadapaproperty.property.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class CreatePropertyRequest {
    @NotBlank private String title;
    private String description;
    @NotBlank private String type;           // PLOT, HOUSE, FLAT, COMMERCIAL, FARM
    @NotNull @Positive private BigDecimal price;
    private BigDecimal areaSqyd;
    @NotNull private Double latitude;
    @NotNull private Double longitude;
    @NotBlank private String address;
    private String landmark;
    @NotBlank private String area;
    @NotBlank private String mandal;
    private String district;
    private String pincode;
    private String sellerId;
    private String reraNumber;
    private String dharaniPattaNumber;
    private String amenities;
    private String mediaUrls;               // JSON array of URLs
    private String thumbnailUrl;
    private int bedrooms;
    private int bathrooms;
    private boolean furnished;
    private String facingDirection;
}
