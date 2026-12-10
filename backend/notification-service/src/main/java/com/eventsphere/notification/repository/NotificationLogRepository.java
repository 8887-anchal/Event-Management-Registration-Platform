package com.eventsphere.notification.repository;

import com.eventsphere.notification.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    boolean existsByMessageId(String messageId);
}
