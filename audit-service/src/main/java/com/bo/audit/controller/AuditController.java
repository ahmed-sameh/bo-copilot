package com.bo.audit.controller;

import com.bo.audit.model.Audit;
import com.bo.common.dto.AuditRequest;
import com.bo.audit.service.AuditService;
import com.bo.common.dto.AuditResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    @Autowired
    private AuditService auditService;

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_audit:write')")
    public ResponseEntity<String> create(@Valid @RequestBody AuditRequest body) {


        Audit audit =  auditService.create(body);

        if (audit != null) {
            return ResponseEntity.status(HttpStatus.CREATED).body("Created audit record");
        }else  {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Bad request");
        }


    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.findById(id));

    }

    @GetMapping
    public List<AuditResponse> search(@RequestParam(required = false) String requestId,
                              @RequestParam(required = false) String userId)
    {
        return auditService.search(requestId, userId);
    }
}