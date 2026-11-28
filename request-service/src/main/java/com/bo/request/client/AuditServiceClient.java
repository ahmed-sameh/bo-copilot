package com.bo.request.client;

import com.bo.common.dto.AuditRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "audit-service", configuration = AuthTokenFeignConfig.class)
public interface AuditServiceClient {

    @PostMapping("/api/audit")
    ResponseEntity<String> create(@RequestBody AuditRequest body);
}
