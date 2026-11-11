package com.bo.common.messaging;

import java.time.Instant;
import java.util.UUID;

/** Every event travels in this envelope so audit-service can store it the same way. */
public record EventEnvelope<T>(
        String eventId,
        String type,
        String source,
        String correlationId,
        Instant occurredAt,
        T payload
) {
    public static <T> EventEnvelope<T> of(String type, String source, String correlationId, T payload) {
        return new EventEnvelope<>(UUID.randomUUID().toString(), type, source, correlationId, Instant.now(), payload);
    }
}
