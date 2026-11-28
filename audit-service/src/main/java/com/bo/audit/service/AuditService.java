package com.bo.audit.service;


import com.bo.audit.model.Audit;
import com.bo.common.dto.AuditRequest;
import com.bo.audit.exception.AuditNotFoundException;
import com.bo.audit.repo.AuditRepo;
import jakarta.validation.Valid;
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
                body.issuedTime() != null ? body.issuedTime() : Instant.now()
        );
        return repository.save(audit);
    }


    @Transactional(readOnly = true)
    public Audit findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new AuditNotFoundException(id));
    }


    @Transactional(readOnly = true)
    public List<Audit> search(String requestId, String userId) {
        if (requestId != null && !requestId.isBlank()) {
            return repository.findByRequestIdOrderByIssuedTimeDesc(requestId);
        }
        if (userId != null && !userId.isBlank()) {
            return repository.findByUserIdOrderByIssuedTimeDesc(userId);
        }
        return repository.findAll();
    }




}
