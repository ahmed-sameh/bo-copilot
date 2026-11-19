package com.bo.request.repo;

import com.bo.request.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, String> {
    List<ServiceRequest> findAllByStatusAndAssignee(String status, String assignee);
}
