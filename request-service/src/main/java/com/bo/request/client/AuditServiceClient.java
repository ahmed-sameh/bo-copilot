package com.bo.request.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "audit-service", configuration = AuthTokenFeignConfig.class)
public interface AuditServiceClient {

    /** Users with the given role and active flag, sorted by username. */

//    this should return response as the response body in audit service
    @GetMapping("/api/audit")
    String search();
}
