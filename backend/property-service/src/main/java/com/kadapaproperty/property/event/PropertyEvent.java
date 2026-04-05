package com.kadapaproperty.property.event;

import lombok.*;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PropertyEvent {
    private String eventType;
    private String propertyId;
    private String agentId;
    private String title;
    private String mandal;
    private String type;
    private BigDecimal price;
    private Double latitude;
    private Double longitude;
}
