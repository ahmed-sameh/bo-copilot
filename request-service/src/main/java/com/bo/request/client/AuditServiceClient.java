package com.bo.request.client;

import com.bo.common.dto.AuditRequest;
import com.bo.common.dto.AuditResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "audit-service", configuration = AuthTokenFeignConfig.class)
public interface AuditServiceClient {

    @PostMapping("/api/audit")
    ResponseEntity<String> create(@RequestBody AuditRequest body);


    @GetMapping("/api/audit")
    ResponseEntity<List<AuditResponse>> search(@RequestParam(required = false) String requestId,
                                               @RequestParam(required = false) String userId);

    @GetMapping("/api/audit/{id}")
    ResponseEntity<AuditResponse> getById(@PathVariable Long id);
}
