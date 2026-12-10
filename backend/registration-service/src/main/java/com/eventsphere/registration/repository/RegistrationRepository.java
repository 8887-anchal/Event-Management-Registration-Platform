package com.eventsphere.registration.repository;

import com.eventsphere.registration.entity.RegistrationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<RegistrationEntity, Long> {

    Optional<RegistrationEntity> findByRegistrationCode(String registrationCode);

    boolean existsByRegistrationCode(String registrationCode);

    List<RegistrationEntity> findTop10ByOrganizationIdOrderByCreatedAtDesc(Long organizationId);

    @Query("""
            SELECT r FROM RegistrationEntity r
            WHERE r.eventId = :eventId
              AND (:ticketCategoryId IS NULL OR r.ticketCategoryId = :ticketCategoryId)
              AND (:fromInstant IS NULL OR r.createdAt >= :fromInstant)
              AND (:toInstant IS NULL OR r.createdAt < :toInstant)
              AND (:search IS NULL
                   OR LOWER(r.attendeeName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.attendeeEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(r.attendeePhone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.registrationCode) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY r.createdAt DESC
            """)
    Page<RegistrationEntity> searchEventParticipants(
            @Param("eventId") Long eventId,
            @Param("ticketCategoryId") Long ticketCategoryId,
            @Param("fromInstant") Instant fromInstant,
            @Param("toInstant") Instant toInstant,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
            SELECT r FROM RegistrationEntity r
            WHERE r.eventId = :eventId
              AND (:ticketCategoryId IS NULL OR r.ticketCategoryId = :ticketCategoryId)
              AND (:fromInstant IS NULL OR r.createdAt >= :fromInstant)
              AND (:toInstant IS NULL OR r.createdAt < :toInstant)
              AND (:search IS NULL
                   OR LOWER(r.attendeeName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.attendeeEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(r.attendeePhone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.registrationCode) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY r.createdAt DESC
            """)
    List<RegistrationEntity> findAllForExport(
            @Param("eventId") Long eventId,
            @Param("ticketCategoryId") Long ticketCategoryId,
            @Param("fromInstant") Instant fromInstant,
            @Param("toInstant") Instant toInstant,
            @Param("search") String search
    );

    @Query("SELECT r.createdAt FROM RegistrationEntity r WHERE r.eventId = :eventId ORDER BY r.createdAt")
    List<Instant> findCreatedAtByEventId(@Param("eventId") Long eventId);

    long countByEventIdAndCheckedInTrue(Long eventId);
}
