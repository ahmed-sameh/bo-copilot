package com.bo.audit.service;


import com.bo.audit.dto.AuditRequest;
import com.bo.audit.exception.AuditNotFoundException;
import com.bo.audit.model.Audit;
import com.bo.audit.repo.AuditRepo;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class AuditService {

    private final AuditRepo repository;

    public AuditService(AuditRepo repository) {
        this.repository = repository;
    }

    public Audit create(@Valid AuditRequest body) {
        Audit audit = new Audit();
        audit.setRequestId(body.requestId());
        audit.setUserName(body.userName());
        audit.setUserId(body.userId());
        audit.setAction(body.action());
        audit.setRequest(body.request());
        audit.setIssuedTime(body.issuedTime() != null ? body.issuedTime() : Instant.now());



        return repository.save(audit);
    }


    @Transactional(readOnly = true)
    public Audit findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new AuditNotFoundException(id));
    }


    @Transactional(readOnly = true)
    public List<Audit> search(String requestId, String userId) {
        if (requestId != null) {
            return repository.findByRequestIdOrderByIssuedTimeDesc(requestId);
        }
        if (userId != null) {
            return repository.findByUserIdOrderByIssuedTimeDesc(userId);
        }
        return repository.findAll();
    }




}
