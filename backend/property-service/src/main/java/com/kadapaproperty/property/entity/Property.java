package com.kadapaproperty.property.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "properties")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Property {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyType type;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price;

    private BigDecimal areaSqyd;
    private BigDecimal pricePerSqyd;

    // Location
    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    private String address;
    private String landmark;
    private String area;
    private String mandal;
    private String district;
    private String pincode;

    // Agent and seller
    @Column(nullable = false)
    private String agentId;

    private String sellerId;

    // Status
    @Enumerated(EnumType.STRING)
    private PropertyStatus status = PropertyStatus.PENDING_REVIEW;

    // Trust
    private boolean verified = false;
    private boolean featured = false;
    private String reraNumber;
    private String dharaniPattaNumber;

    // Metrics
    private int viewsCount = 0;
    private int enquiriesCount = 0;
    private int wishlistCount = 0;

    // Amenities stored as comma-separated
    private String amenities;

    // Media URLs stored as JSON
    @Column(columnDefinition = "TEXT")
    private String mediaUrls;

    @Column(columnDefinition = "TEXT")
    private String thumbnailUrl;

    private int bedrooms;
    private int bathrooms;
    private boolean isFurnished;

    private String facingDirection;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    private LocalDateTime featuredUntil;

    public enum PropertyType {
        PLOT, HOUSE, FLAT, COMMERCIAL, FARM, VILLA, AGRICULTURAL
    }

    public enum PropertyStatus {
        PENDING_REVIEW, ACTIVE, SOLD, RENTED, INACTIVE, REJECTED
    }
}
