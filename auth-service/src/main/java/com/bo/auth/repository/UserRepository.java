package com.bo.auth.repository;

import com.bo.auth.entity.User;
import com.bo.common.security.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    // Both filters are optional: a null parameter means "don't filter on this field".
    // Sorted by username so callers (e.g. request-service's round robin) get a stable order.
    @Query("""
            SELECT u FROM User u
            WHERE (:role IS NULL OR u.role = :role)
              AND (:active IS NULL OR u.active = :active)
            ORDER BY u.username ASC
            """)
    Page<User> findAllByFilters(@Param("role") Role role, @Param("active") Boolean active, Pageable pageable);

    /** Active users with the given role, sorted by username (stable order for round robin). */
    List<User> findByRoleAndActiveTrueOrderByUsernameAsc(Role role);
}


