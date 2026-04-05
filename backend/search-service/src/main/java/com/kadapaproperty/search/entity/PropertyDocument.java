package com.kadapaproperty.search.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Document(indexName = "properties")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Setting(settingPath = "elasticsearch-settings.json")
public class PropertyDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String title;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Keyword)
    private String type;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Double)
    private BigDecimal price;

    @Field(type = FieldType.Double)
    private BigDecimal areaSqyd;

    @Field(type = FieldType.Double)
    private BigDecimal pricePerSqyd;

    // Geo point — enables geo_distance queries
    @GeoPointField
    private GeoPoint location;

    @Field(type = FieldType.Keyword)
    private String mandal;

    @Field(type = FieldType.Keyword)
    private String area;

    @Field(type = FieldType.Keyword)
    private String district;

    private String pincode;

    @Field(type = FieldType.Keyword)
    private String agentId;

    private String thumbnailUrl;
    private String address;
    private String landmark;

    private boolean verified;
    private boolean featured;
    private int bedrooms;
    private int bathrooms;

    @Field(type = FieldType.Date)
    private LocalDateTime createdAt;

    @Data @AllArgsConstructor @NoArgsConstructor
    public static class GeoPoint {
        private double lat;
        private double lon;
    }
}
