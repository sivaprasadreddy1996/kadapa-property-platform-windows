package com.kadapaproperty.notification.repository;

import com.kadapaproperty.notification.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, String> {
    List<NotificationLog> findByReferenceId(String referenceId);
    List<NotificationLog> findByStatusAndRetryCountLessThan(
        NotificationLog.NotificationStatus status, int maxRetries);
}
