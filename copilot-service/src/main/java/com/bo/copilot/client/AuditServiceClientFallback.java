package com.bo.copilot.client;

import com.bo.common.audit.AuditEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Used by the circuit breaker when audit-service is down or too slow. */
@Component
public class AuditServiceClientFallback implements AuditServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AuditServiceClientFallback.class);

    @Override
    public Map<String, Object> ping() {
        return Map.of("service", "audit-service", "status", "UNAVAILABLE (fallback)");
    }

    @Override
    public void record(AuditEvent event) {
        log.warn("audit-service unavailable, event not recorded: type={}", event.type());
    }
}
