package com.bo.audit.api;

import com.bo.audit.messaging.AuditEventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Wiring check: how many RabbitMQ events audit-service has consumed since startup. */
@RestController
public class EventStatsController {

    private final AuditEventListener listener;

    public EventStatsController(AuditEventListener listener) {
        this.listener = listener;
    }

    @GetMapping("/api/audit/ping/events")
    public Map<String, Object> stats() {
        return Map.of("eventsReceived", listener.receivedCount());
    }
}
