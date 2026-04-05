package com.kadapaproperty.alert.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "wishlist",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id","property_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Wishlist {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String userId;
    @Column(nullable = false) private String propertyId;
    private String propertyTitle;
    private String thumbnailUrl;
    private String mandal;
    private java.math.BigDecimal priceAtSave;

    @CreationTimestamp private LocalDateTime savedAt;
}
