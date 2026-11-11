package com.bo.copilot.client;

import org.springframework.stereotype.Component;

import java.util.Map;

/** Used by the circuit breaker when request-service is down or too slow. */
@Component
public class RequestServiceClientFallback implements RequestServiceClient {
    @Override
    public Map<String, Object> ping() {
        return Map.of("service", "request-service", "status", "UNAVAILABLE (fallback)");
    }
}
