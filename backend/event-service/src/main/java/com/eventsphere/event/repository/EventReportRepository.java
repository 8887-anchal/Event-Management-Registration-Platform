package com.eventsphere.event.repository;

import com.eventsphere.event.entity.EventReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventReportRepository extends JpaRepository<EventReportEntity, Long> {
    List<EventReportEntity> findAllByOrderByCreatedAtDesc();
    void deleteByEventId(Long eventId);
}
