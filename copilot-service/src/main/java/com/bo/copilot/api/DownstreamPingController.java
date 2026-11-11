package com.bo.copilot.api;

import com.bo.common.audit.AuditEvent;
import com.bo.copilot.client.AuditServiceClient;
import com.bo.copilot.client.RequestServiceClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Wiring check for service-to-service communication (all REST through Feign + Eureka):
 *  - pings request-service and audit-service
 *  - sends one audit event to audit-service
 */
@RestController
public class DownstreamPingController {

    private final RequestServiceClient requestService;
    private final AuditServiceClient auditService;

    public DownstreamPingController(RequestServiceClient requestService, AuditServiceClient auditService) {
        this.requestService = requestService;
        this.auditService = auditService;
    }

    @GetMapping("/api/copilot/ping/downstream")
    public Map<String, Object> pingDownstream() {
        AuditEvent event = AuditEvent.of("system.ping", "copilot-service", null,
                "SYSTEM", "ping", Map.of("message", "hello from copilot-service"));
        auditService.record(event);
        return Map.of(
                "requestService", requestService.ping(),
                "auditService", auditService.ping(),
                "auditEventId", event.eventId());
    }
}
