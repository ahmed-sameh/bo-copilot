package com.bo.audit.service;


import com.bo.audit.model.Audit;
import com.bo.common.dto.AuditRequest;
import com.bo.audit.exception.AuditNotFoundException;
import com.bo.audit.repo.AuditRepo;
import com.bo.common.dto.AuditResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AuditService {

    private final AuditRepo repository;

    public AuditService(AuditRepo repository) {
        this.repository = repository;
    }

    @Transactional
    public Audit create(@Valid AuditRequest body) {
        Audit audit = new Audit(
                body.requestId(),
                body.userName(),
                body.userId(),
                body.action(),
                body.requestDetails(),
                body.issuedTime() != null ? body.issuedTime() : Instant.now()
        );
        return repository.save(audit);
    }


    @Transactional(readOnly = true)
    public AuditResponse findById(Long id) {
        Audit audit = repository.findById(id).orElseThrow(() -> new AuditNotFoundException(id));

        AuditResponse auditResponse = new AuditResponse();
        auditResponse.setAction(audit.getAction());
        auditResponse.setIssuedTime(audit.getIssuedTime());
        auditResponse.setId(audit.getId());
        auditResponse.setRequestId(audit.getRequestId());
        auditResponse.setUserId(audit.getUserId());
        auditResponse.setUserName(audit.getUserName());
        auditResponse.setRequestDetails(audit.getRequest());

        return auditResponse;
    }


    @Transactional(readOnly = true)
    public List<AuditResponse> search(String requestId, String userId) {
        List<Audit> auditList;

        if (requestId != null && !requestId.isBlank()) {
            auditList = repository.findByRequestIdOrderByIssuedTimeDesc(requestId);
        } else if (userId != null && !userId.isBlank()) {
            auditList = repository.findByUserIdOrderByIssuedTimeDesc(userId);
        } else {
            auditList = repository.findAll(Sort.by(Sort.Direction.DESC, "issuedTime"));
        }

        return auditList.stream()
                .map(this::toResponse)
                .toList();
    }



    private AuditResponse toResponse(Audit audit) {
        AuditResponse response = new AuditResponse();
        response.setId(audit.getId());
        response.setRequestId(audit.getRequestId());
        response.setUserId(audit.getUserId());
        response.setUserName(audit.getUserName());
        response.setAction(audit.getAction());
        response.setIssuedTime(audit.getIssuedTime());
        response.setRequestDetails(audit.getRequest());
        return response;
    }


}
