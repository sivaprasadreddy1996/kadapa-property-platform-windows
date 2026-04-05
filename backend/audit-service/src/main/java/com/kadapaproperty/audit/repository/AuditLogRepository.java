package com.kadapaproperty.audit.repository;

import com.kadapaproperty.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByTsDesc(String entityType, String entityId);

    Page<AuditLog> findByEntityTypeOrderByTsDesc(String entityType, Pageable pageable);

    Page<AuditLog> findByActorIdOrderByTsDesc(String actorId, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.ts BETWEEN :from AND :to ORDER BY a.ts DESC")
    Page<AuditLog> findByDateRange(@Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to,
                                    Pageable pageable);

    // RERA compliance export — all property events with RERA number
    @Query("SELECT a FROM AuditLog a WHERE a.reraNumber=:reraNumber ORDER BY a.ts ASC")
    List<AuditLog> findByReraNumber(@Param("reraNumber") String reraNumber);

    // Suspicious activity — actor performing many actions in short time
    @Query("SELECT a.actorId, COUNT(a) AS cnt FROM AuditLog a WHERE a.ts > :since " +
           "GROUP BY a.actorId HAVING COUNT(a) > :threshold")
    List<Object[]> findHighActivityActors(@Param("since") LocalDateTime since,
                                          @Param("threshold") long threshold);
}
