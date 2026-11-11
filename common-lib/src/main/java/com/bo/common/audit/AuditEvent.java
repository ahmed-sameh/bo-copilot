package com.bo.common.audit;

import com.bo.common.web.CorrelationId;
import org.slf4j.MDC;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Shared contract for audit records. Services send it to audit-service with
 * POST /internal/audit/events (through a Feign AuditClient).
 *
 * Example types: request.submitted, request.approved, request.rejected,
 * request.executed, copilot.ai-call.completed
 */
public record AuditEvent(
        String eventId,
        String type,
        String source,          // service that sent it, e.g. request-service
        String actorId,         // user id from the JWT, if any
        String entityType,      // e.g. SERVICE_REQUEST
        String entityId,        // e.g. 42
        String correlationId,
        Instant occurredAt,
        Map<String, Object> details
) {
    public static AuditEvent of(String type, String source, String actorId,
                                String entityType, String entityId, Map<String, Object> details) {
        return new AuditEvent(UUID.randomUUID().toString(), type, source, actorId, entityType, entityId,
                MDC.get(CorrelationId.MDC_KEY), Instant.now(), details);
    }
}
