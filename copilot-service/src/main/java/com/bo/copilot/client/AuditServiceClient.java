package com.bo.copilot.client;

import com.bo.common.audit.AuditEvent;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * Calls audit-service by its Eureka name. Use record() for AI usage and agent events, e.g.
 *   auditClient.record(AuditEvent.of("copilot.ai-call.completed", "copilot-service", userId,
 *                                    "QA_RUN", runId, Map.of("promptTokens", 812, "completionTokens", 164)));
 */
@FeignClient(name = "audit-service", fallback = AuditServiceClientFallback.class)
public interface AuditServiceClient {

    @GetMapping("/api/audit/ping")
    Map<String, Object> ping();

    @PostMapping("/internal/audit/events")
    void record(@RequestBody AuditEvent event);
}
