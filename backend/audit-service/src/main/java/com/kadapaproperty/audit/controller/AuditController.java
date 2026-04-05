package com.kadapaproperty.audit.controller;

import com.kadapaproperty.audit.entity.AuditLog;
import com.kadapaproperty.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController @RequestMapping("/api/v1/audit") @RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    // Entity timeline — show full history of a property/enquiry
    @GetMapping("/{entityType}/{entityId}/timeline")
    public ResponseEntity<List<AuditLog>> timeline(
            @PathVariable String entityType,
            @PathVariable String entityId,
            @RequestHeader("X-User-Role") String role) {
        if (!List.of("ADMIN", "AGENT").contains(role)) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(auditService.getEntityTimeline(entityType.toUpperCase(), entityId));
    }

    // Recent logs — admin only
    @GetMapping("/recent")
    public ResponseEntity<Page<AuditLog>> recent(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(auditService.getRecentLogs(page, size));
    }

    // Date range — for RERA compliance reporting
    @GetMapping("/range")
    public ResponseEntity<Page<AuditLog>> byRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(auditService.getByDateRange(from, to, page, size));
    }

    // RERA compliance — full audit trail for a RERA number
    @GetMapping("/rera/{reraNumber}")
    public ResponseEntity<List<AuditLog>> reraCompliance(
            @PathVariable String reraNumber,
            @RequestHeader("X-User-Role") String role) {
        if (!List.of("ADMIN", "AGENT").contains(role)) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(auditService.getReraCompliance(reraNumber));
    }
}
