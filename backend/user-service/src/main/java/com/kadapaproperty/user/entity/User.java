package com.kadapaproperty.user.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String mobile;

    private String name;
    private String email;
    private String profilePhotoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private KycStatus kycStatus = KycStatus.PENDING;

    private String aadhaarMasked;
    private boolean aadhaarVerified = false;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Language preferredLanguage = Language.ENGLISH;

    @Builder.Default
    private boolean active = true;
    private String fcmToken;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public enum UserRole { BUYER, SELLER, AGENT, ADMIN }
    public enum KycStatus { PENDING, SUBMITTED, VERIFIED, REJECTED }
    public enum Language { ENGLISH, TELUGU }
}
