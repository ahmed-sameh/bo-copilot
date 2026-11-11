package com.bo.request.client;

import com.bo.common.audit.AuditEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** If audit-service is down, log a warning and let the main action continue. */
@Component
public class AuditClientFallback implements AuditClient {

    private static final Logger log = LoggerFactory.getLogger(AuditClientFallback.class);

    @Override
    public void record(AuditEvent event) {
        log.warn("audit-service unavailable, event not recorded: type={} entity={}:{}",
                event.type(), event.entityType(), event.entityId());
    }
}
