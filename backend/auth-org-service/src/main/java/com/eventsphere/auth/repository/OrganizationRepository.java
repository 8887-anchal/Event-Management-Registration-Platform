package com.eventsphere.auth.repository;

import com.eventsphere.auth.entity.Organization;
import com.eventsphere.common.security.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    Optional<Organization> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsBySlug(String slug);

    @Query("""
            SELECT o FROM Organization o
            WHERE o.role = :role
              AND (:search IS NULL OR LOWER(o.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(o.email) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY o.createdAt DESC
            """)
    Page<Organization> searchByRole(@Param("role") Role role, @Param("search") String search, Pageable pageable);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
