package com.bo.copilot.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * Calls request-service by its Eureka name (no host/port). The user's JWT and correlation ID
 * are forwarded automatically (see common-lib FeignForwardingAutoConfiguration).
 * Later: add POST /api/requests here so the Request Preparation agent can save a draft.
 */
@FeignClient(name = "request-service", fallback = RequestServiceClientFallback.class)
public interface RequestServiceClient {

    @GetMapping("/api/requests/ping")
    Map<String, Object> ping();
}
