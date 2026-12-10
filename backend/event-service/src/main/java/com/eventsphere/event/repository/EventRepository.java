package com.eventsphere.event.repository;

import com.eventsphere.event.entity.EventEntity;
import com.eventsphere.event.entity.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<EventEntity, Long> {

    List<EventEntity> findByOrganizationIdOrderByEventDateAscCreatedAtDesc(Long organizationId);

    Optional<EventEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("""
            SELECT e FROM EventEntity e
            WHERE e.status = 'PUBLISHED' AND e.orgActive = true
              AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.organizationName) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR LOWER(e.category) = LOWER(:category))
            ORDER BY e.eventDate ASC, e.createdAt DESC
            """)
    Page<EventEntity> findPublicEvents(@Param("search") String search, @Param("category") String category, Pageable pageable);

    @Query("""
            SELECT e FROM EventEntity e
            WHERE (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.organizationName) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.createdAt DESC
            """)
    Page<EventEntity> searchAllForAdmin(@Param("search") String search, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE EventEntity e
            SET e.totalRegistrations = e.totalRegistrations + 1
            WHERE e.id = :eventId
              AND e.status = 'PUBLISHED'
              AND e.orgActive = true
              AND (e.maxRegistrations IS NULL OR e.totalRegistrations < e.maxRegistrations)
            """)
    int tryIncrementRegistrationCount(@Param("eventId") Long eventId);

    @Modifying
    @Query("""
            UPDATE EventEntity e
            SET e.totalRegistrations = CASE WHEN e.totalRegistrations > 0 THEN e.totalRegistrations - 1 ELSE 0 END
            WHERE e.id = :eventId
            """)
    int decrementRegistrationCount(@Param("eventId") Long eventId);

    @Modifying
    @Query("UPDATE EventEntity e SET e.orgActive = :active WHERE e.organizationId = :orgId")
    int updateOrgActiveStatus(@Param("orgId") Long orgId, @Param("active") boolean active);

    long countByStatus(EventStatus status);
}
