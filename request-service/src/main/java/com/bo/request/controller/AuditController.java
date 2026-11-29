package com.bo.request.controller;

import com.bo.common.dto.AuditResponse;
import com.bo.common.util.Constants;
import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtUser;
import com.bo.request.client.AuditServiceClient;
import com.bo.request.service.RequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(Constants.API_BASE_PATH + "/audit-log")
@RequiredArgsConstructor
public class AuditController {

    private final AuditServiceClient auditServiceClient;
    private final RequestService requestService;

    @GetMapping("/{id}")
    public ResponseEntity<AuditResponse> getById(@PathVariable Long id) {
        return auditServiceClient.getById(id);

    }

    /**
     * SUPERVISOR: search everything. MAKER / CHECKER: only the audit trail of one request
     * they created or that is assigned to them (?requestId=...), otherwise 403.
     */
    @GetMapping
    public ResponseEntity<List<AuditResponse>> search(@RequestParam(required = false) String requestId,
                                      @RequestParam(required = false) String userId,
                                      @AuthenticationPrincipal JwtUser user) {
        if (user.role() != Role.SUPERVISOR) {
            if (requestId == null || !requestService.isCreatorOrAssignee(requestId, user.username())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only see the audit trail of your own requests");
            }
            userId = null;   // an employee cannot search by another user
        }
        return auditServiceClient.search(requestId, userId);
    }

}
