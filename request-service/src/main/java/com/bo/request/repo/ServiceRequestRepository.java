package com.bo.request.repo;

import com.bo.common.enums.RequestStatus;
import com.bo.request.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
    List<ServiceRequest> findAllByFilters(@Param("status") RequestStatus status,
                                          @Param("username") String username);

    /** Drafts still waiting for a checker. Rows from before V5 (no created_by) are left alone. */
    List<ServiceRequest> findTop100ByStatusAndAssigneeIsNullAndCreatedByIsNotNullOrderByCreatedAtAsc(RequestStatus status);
}
