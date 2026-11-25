package com.bo.request.repo;

import com.bo.common.enums.RequestStatus;
import com.bo.request.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, String> {

    // Both filters are optional: a null parameter means "don't filter on this field".
    @Query("""
            SELECT r FROM ServiceRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:assignee IS NULL OR r.assignee = :assignee)
            ORDER BY r.createdAt DESC
            """)
    List<ServiceRequest> findAllByFilters(@Param("status") RequestStatus status,
                                          @Param("assignee") String assignee);
}
