package com.bo.request.controller;

import com.bo.common.dto.AuditResponse;
import com.bo.common.util.Constants;
import com.bo.request.client.AuditServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(Constants.API_BASE_PATH + "/audit-log")
@RequiredArgsConstructor
public class AuditController {

    private final AuditServiceClient auditServiceClient;

    @GetMapping("/{id}")
    public ResponseEntity<AuditResponse> getById(@PathVariable Long id) {
        return auditServiceClient.getById(id);

    }

    @GetMapping
    public ResponseEntity<List<AuditResponse>> search(@RequestParam(required = false) String requestId,
                                      @RequestParam(required = false) String userId) {
        return auditServiceClient.search(requestId, userId);
    }

}
