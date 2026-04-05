package com.kadapaproperty.alert.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateWishlistRequest {
    private String propertyId;
    private String title;
    private String thumbnailUrl;
    private String mandal;
    private BigDecimal price;
}
