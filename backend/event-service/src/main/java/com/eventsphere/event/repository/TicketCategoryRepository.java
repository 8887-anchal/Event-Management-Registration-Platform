package com.eventsphere.event.repository;

import com.eventsphere.event.entity.TicketCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TicketCategoryRepository extends JpaRepository<TicketCategoryEntity, Long> {

    List<TicketCategoryEntity> findByEventIdOrderBySortOrderAscIdAsc(Long eventId);

    List<TicketCategoryEntity> findByEventIdInOrderBySortOrderAscIdAsc(Collection<Long> eventIds);

    void deleteByEventId(Long eventId);

    @Modifying
    @Query("""
            UPDATE TicketCategoryEntity t
            SET t.registeredCount = t.registeredCount + 1
            WHERE t.id = :categoryId
              AND t.eventId = :eventId
              AND t.active = true
              AND t.registeredCount < t.capacity
            """)
    int tryReserveSeat(@Param("categoryId") Long categoryId, @Param("eventId") Long eventId);

    @Modifying
    @Query("""
            UPDATE TicketCategoryEntity t
            SET t.registeredCount = CASE WHEN t.registeredCount > 0 THEN t.registeredCount - 1 ELSE 0 END
            WHERE t.id = :categoryId AND t.eventId = :eventId
            """)
    int releaseSeat(@Param("categoryId") Long categoryId, @Param("eventId") Long eventId);
}
