package com.kadapaproperty.audit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.audit.entity.AuditLog;
import com.kadapaproperty.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service @RequiredArgsConstructor @Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    // ── Kafka consumers — one per topic ────────────────────────────────────

    @KafkaListener(topics = "property.created", groupId = "audit-service")
    public void onPropertyCreated(String payload) {
        writeLog(payload, "PROPERTY", "CREATED", "SYSTEM");
    }

    @KafkaListener(topics = "property.updated", groupId = "audit-service")
    public void onPropertyUpdated(String payload) {
        writeLog(payload, "PROPERTY", "UPDATED", "AGENT");
    }

    @KafkaListener(topics = "property.sold", groupId = "audit-service")
    public void onPropertySold(String payload) {
        writeLog(payload, "PROPERTY", "STATUS_CHANGED:SOLD", "AGENT");
    }

    @KafkaListener(topics = "enquiry.created", groupId = "audit-service")
    public void onEnquiryCreated(String payload) {
        writeLog(payload, "ENQUIRY", "CREATED", "BUYER");
    }

    @KafkaListener(topics = "deal.closed", groupId = "audit-service")
    public void onDealClosed(String payload) {
        writeLog(payload, "ENQUIRY", "DEAL_CLOSED", "AGENT");
    }

    @KafkaListener(topics = "payment.success", groupId = "audit-service")
    public void onPaymentSuccess(String payload) {
        writeLog(payload, "PAYMENT", "SUCCESS", "USER");
    }

    @KafkaListener(topics = "visit.scheduled", groupId = "audit-service")
    public void onVisitScheduled(String payload) {
        writeLog(payload, "VISIT", "SCHEDULED", "BUYER");
    }

    @KafkaListener(topics = "visit.completed", groupId = "audit-service")
    public void onVisitCompleted(String payload) {
        writeLog(payload, "VISIT", "COMPLETED", "AGENT");
    }

    // ── Direct audit write (for admin actions) ─────────────────────────────

    @Transactional
    public AuditLog writeDirectLog(String entityType, String entityId, String action,
                                    String actorId, String actorRole,
                                    Object oldVal, Object newVal) {
        try {
            return auditLogRepository.save(AuditLog.builder()
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .actorId(actorId)
                .actorRole(actorRole)
                .oldValue(oldVal != null ? objectMapper.writeValueAsString(oldVal) : null)
                .newValue(newVal != null ? objectMapper.writeValueAsString(newVal) : null)
                .ts(LocalDateTime.now())
                .build());
        } catch (Exception e) {
            log.error("Failed to write direct audit log: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    // ── Query methods ──────────────────────────────────────────────────────

    public List<AuditLog> getEntityTimeline(String entityType, String entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByTsDesc(entityType, entityId);
    }

    public Page<AuditLog> getRecentLogs(int page, int size) {
        return auditLogRepository.findAll(PageRequest.of(page, size, Sort.by("ts").descending()));
    }

    public Page<AuditLog> getByDateRange(LocalDateTime from, LocalDateTime to, int page, int size) {
        return auditLogRepository.findByDateRange(from, to, PageRequest.of(page, size));
    }

    public List<AuditLog> getReraCompliance(String reraNumber) {
        return auditLogRepository.findByReraNumber(reraNumber);
    }

    // ── Internal helper ────────────────────────────────────────────────────

    @Transactional
    @SuppressWarnings("unchecked")
    private void writeLog(String payload, String entityType, String action, String actorRole) {
        try {
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);

            // Resolve entity ID from event
            String entityId = resolveEntityId(event, entityType);

            AuditLog log = AuditLog.builder()
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .actorId((String) event.get("agentId") != null
                    ? (String) event.get("agentId")
                    : (String) event.get("userId"))
                .actorRole(actorRole)
                .newValue(payload)
                .reraNumber((String) event.get("reraNumber"))
                .ts(LocalDateTime.now())
                .build();

            auditLogRepository.save(log);
        } catch (Exception e) {
            this.log.error("Failed to write audit log for {}/{}: {}", entityType, action, e.getMessage());
        }
    }

    private String resolveEntityId(Map<String, Object> event, String entityType) {
        return switch (entityType) {
            case "PROPERTY" -> (String) event.getOrDefault("propertyId", "unknown");
            case "ENQUIRY"  -> (String) event.getOrDefault("enquiryId",  "unknown");
            case "PAYMENT"  -> (String) event.getOrDefault("paymentId",  "unknown");
            case "VISIT"    -> (String) event.getOrDefault("visitId",    "unknown");
            default         -> "unknown";
        };
    }
}
