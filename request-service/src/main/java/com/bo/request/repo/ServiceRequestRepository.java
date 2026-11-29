package com.bo.request.repo;

import com.bo.common.enums.RequestStatus;
import com.bo.request.entity.ServiceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, String> {

    // Both filters are optional: a null parameter means "don't filter on this field".
    // A user sees the requests they created (MAKER) and the ones assigned to them (CHECKER).
    @Query("""
            SELECT r FROM ServiceRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:username IS NULL OR r.createdBy = :username OR r.assignee = :username)
            ORDER BY r.createdAt DESC
            """)
    Page<ServiceRequest> findAllByFilters(@Param("status") RequestStatus status,
                                          @Param("username") String username,
                                          Pageable pageable);

    /** Requests one user created (MAKER screen "My Requests"). status is optional. */
    @Query("""
            SELECT r FROM ServiceRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND r.createdBy = :username
            ORDER BY r.createdAt DESC
            """)
    Page<ServiceRequest> findCreatedBy(@Param("status") RequestStatus status,
                                       @Param("username") String username,
                                       Pageable pageable);

    /** Requests assigned to one checker (CHECKER screen "Assigned to Me"). status is optional. */
    @Query("""
            SELECT r FROM ServiceRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND r.assignee = :username
            ORDER BY r.createdAt DESC
            """)
    Page<ServiceRequest> findAssignedTo(@Param("status") RequestStatus status,
                                        @Param("username") String username,
                                        Pageable pageable);

    /**
     * Moves every request in {@code from} to {@code to} in one UPDATE. A bulk update skips
     * @UpdateTimestamp, so updated_at is set explicitly. Returns the number of rows changed.
     */
    @Modifying
    @Query("""
            UPDATE ServiceRequest r
            SET r.status = :to, r.updatedAt = :now
            WHERE r.status = :from
            """)
    int updateStatus(@Param("from") RequestStatus from,
                     @Param("to") RequestStatus to,
                     @Param("now") Instant now);

    /** Drafts still waiting for a checker. Rows from before V5 (no created_by) are left alone. */
    List<ServiceRequest> findTop100ByStatusAndAssigneeIsNullAndCreatedByIsNotNullOrderByCreatedAtAsc(RequestStatus status);
}
