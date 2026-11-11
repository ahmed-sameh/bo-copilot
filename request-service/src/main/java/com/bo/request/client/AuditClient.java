package com.bo.request.client;

import com.bo.common.audit.AuditEvent;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Sends audit events to audit-service (found through Eureka).
 * Usage later, e.g. after an approval:
 *   auditClient.record(AuditEvent.of("request.approved", "request-service", supervisorId,
 *                                    "SERVICE_REQUEST", requestId.toString(), Map.of("comment", comment)));
 */
@FeignClient(name = "audit-service", contextId = "requestAuditClient", fallback = AuditClientFallback.class)
public interface AuditClient {

    @PostMapping("/internal/audit/events")
    void record(@RequestBody AuditEvent event);
}
