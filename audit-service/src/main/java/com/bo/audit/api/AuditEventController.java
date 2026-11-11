package com.bo.audit.api;

import com.bo.common.audit.AuditEvent;
import com.bo.common.web.CorrelationId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Other services send audit events here through Feign.
 * /internal/** is never routed by the gateway, so only services call it.
 * Later: save each event into the audit_events table instead of only logging it.
 */
@RestController
public class AuditEventController {

    private static final Logger log = LoggerFactory.getLogger(AuditEventController.class);
    private final AtomicLong received = new AtomicLong();

    @PostMapping("/internal/audit/events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void record(@RequestBody AuditEvent event) {
        if (event.correlationId() != null) {
            MDC.put(CorrelationId.MDC_KEY, event.correlationId());
        }
        long count = received.incrementAndGet();
        log.info("audit event #{}: type={} source={} entity={}:{} actor={}",
                count, event.type(), event.source(), event.entityType(), event.entityId(), event.actorId());
    }

    /** Wiring check: how many audit events arrived since startup. */
    @GetMapping("/api/audit/ping/events")
    public Map<String, Object> stats() {
        return Map.of("eventsReceived", received.get());
    }
}
