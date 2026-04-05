package com.kadapaproperty.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_log")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String userId;
    private String mobile;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    @Column(columnDefinition = "TEXT")
    private String message;

    private String title;
    private String referenceId;   // propertyId or enquiryId
    private String referenceType; // PROPERTY, ENQUIRY

    @Enumerated(EnumType.STRING)
    private NotificationStatus status = NotificationStatus.PENDING;

    private String errorMessage;
    private int retryCount = 0;

    @CreationTimestamp
    private LocalDateTime sentAt;

    public enum NotificationType { SMS, PUSH, WHATSAPP }
    public enum NotificationStatus { PENDING, SENT, FAILED, DELIVERED }
}
