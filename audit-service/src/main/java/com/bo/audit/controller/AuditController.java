package com.bo.audit.controller;

import com.bo.audit.dto.AuditRequest;
import com.bo.audit.model.Audit;
import com.bo.audit.repo.AuditRepo;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditRepo repository;

    public AuditController(AuditRepo repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<Audit> create(@Valid @RequestBody AuditRequest body) {
        Audit audit = new Audit();
        audit.setRequestId(body.requestId());
        audit.setUserName(body.userName());
        audit.setUserId(body.userId());
        audit.setAction(body.action());
        audit.setRequest(body.request());
        audit.setIssuedTime(body.issuedTime() != null ? body.issuedTime() : Instant.now());

        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(audit));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Audit> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Audit> search(@RequestParam(required = false) String requestId,
                              @RequestParam(required = false) String userId) {
        if (requestId != null) {
            return repository.findByRequestIdOrderByIssuedTimeDesc(requestId);
        }
        if (userId != null) {
            return repository.findByUserIdOrderByIssuedTimeDesc(userId);
        }
        return repository.findAll();
    }
}