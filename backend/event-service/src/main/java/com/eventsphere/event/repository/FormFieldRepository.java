package com.eventsphere.event.repository;

import com.eventsphere.event.entity.FormFieldEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FormFieldRepository extends JpaRepository<FormFieldEntity, Long> {
    List<FormFieldEntity> findByEventIdOrderBySortOrderAscIdAsc(Long eventId);
    void deleteByEventId(Long eventId);
}
