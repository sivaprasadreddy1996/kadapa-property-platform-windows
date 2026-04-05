package com.kadapaproperty.property.dto;

import com.kadapaproperty.property.entity.Property;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PropertyTypeCountResponse {
    private Property.PropertyType type;
    private long activeListings;
}
