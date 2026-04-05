package com.kadapaproperty.alert.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "saved_search")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SavedSearch {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String buyerId;
    private String buyerMobile;
    private String buyerFcmToken;
    private String name;

    // Filter criteria stored as JSON
    @Column(columnDefinition = "TEXT", nullable = false)
    private String filtersJson;

    private boolean notifySms  = true;
    private boolean notifyPush = true;
    private boolean active     = true;

    private int alertsSentCount = 0;
    private LocalDateTime lastAlertAt;

    @CreationTimestamp private LocalDateTime createdAt;
}
