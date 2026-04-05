package com.kadapaproperty.audit.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log", indexes = {
    @Index(name = "idx_audit_entity", columnList = "entity_type, entity_id"),
    @Index(name = "idx_audit_ts",     columnList = "ts DESC")
})
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String entityType;   // PROPERTY | USER | ENQUIRY | PAYMENT | VISIT

    @Column(nullable = false, length = 36)
    private String entityId;

    @Column(nullable = false, length = 50)
    private String action;       // CREATED | UPDATED | STATUS_CHANGED | DELETED | VERIFIED | FEATURED

    private String actorId;      // who performed the action
    private String actorRole;    // AGENT | BUYER | ADMIN | SYSTEM

    @Column(columnDefinition = "TEXT")
    private String oldValue;     // JSON snapshot before change

    @Column(columnDefinition = "TEXT")
    private String newValue;     // JSON snapshot after change

    private String ipAddress;
    private String reraNumber;   // populated for property events (RERA compliance)

    @Column(nullable = false, updatable = false)
    private LocalDateTime ts = LocalDateTime.now();

    // Immutability enforced — no @UpdateTimestamp, no setters for ts/id
    @PreUpdate
    private void preventUpdate() {
        throw new UnsupportedOperationException("Audit logs are immutable");
    }
}
