package com.bo.audit.repo;

import com.bo.audit.model.Audit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditRepo extends JpaRepository<Audit, Long> {

    List<Audit> findByRequestIdOrderByIssuedTimeDesc(String requestId);

    List<Audit> findByUserIdOrderByIssuedTimeDesc(String userId);
}
