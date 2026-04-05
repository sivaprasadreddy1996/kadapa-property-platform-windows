package com.kadapaproperty.visit.repository;

import com.kadapaproperty.visit.entity.SiteVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface VisitRepository extends JpaRepository<SiteVisit, String> {
    List<SiteVisit> findByAgentIdOrderByScheduledAtAsc(String agentId);
    List<SiteVisit> findByBuyerIdOrderByScheduledAtAsc(String buyerId);
    List<SiteVisit> findByPropertyIdOrderByScheduledAtAsc(String propertyId);

    @Query("SELECT v FROM SiteVisit v WHERE v.agentId=:agentId AND v.scheduledAt BETWEEN :start AND :end")
    List<SiteVisit> findAgentVisitsInRange(@Param("agentId") String agentId,
                                           @Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);

    @Query("SELECT v FROM SiteVisit v WHERE v.agentId=:agentId AND v.status <> 'CANCELLED' " +
           "AND v.scheduledAt BETWEEN :start AND :end ORDER BY v.scheduledAt ASC")
    List<SiteVisit> findBusyVisits(@Param("agentId") String agentId,
                                   @Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end);

    // For sending reminders — visits in next 1 hour not yet reminded
    @Query("SELECT v FROM SiteVisit v WHERE v.status='SCHEDULED' AND v.reminderSent1h=false " +
           "AND v.scheduledAt BETWEEN :now AND :oneHourLater")
    List<SiteVisit> findVisitsNeedingHourReminder(@Param("now") LocalDateTime now,
                                                    @Param("oneHourLater") LocalDateTime oneHourLater);
}
