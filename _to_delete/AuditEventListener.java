package com.bo.audit.messaging;

import com.bo.audit.config.AuditQueueConfig;
import com.bo.common.messaging.EventEnvelope;
import com.bo.common.web.CorrelationId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/** Receives every event. Later: save each one into the audit_events table. */
@Component
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);
    private final AtomicLong received = new AtomicLong();

    @RabbitListener(queues = AuditQueueConfig.QUEUE)
    public void onEvent(EventEnvelope<Object> event) {
        MDC.put(CorrelationId.MDC_KEY, event.correlationId());
        try {
            long count = received.incrementAndGet();
            log.info("event #{} received: type={} source={} id={}", count, event.type(), event.source(), event.eventId());
        } finally {
            MDC.remove(CorrelationId.MDC_KEY);
        }
    }

    public long receivedCount() {
        return received.get();
    }
}
