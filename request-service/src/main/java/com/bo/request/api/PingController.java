package com.bo.request.api;

import com.bo.common.web.CorrelationId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/** Wiring check only (public). Delete or keep for smoke tests once real endpoints exist. */
@RestController
public class PingController {

    private static final Logger log = LoggerFactory.getLogger(PingController.class);

    @Value("${spring.application.name}")
    private String service;

    @GetMapping("/api/requests/ping")
    public Map<String, Object> ping() {
        log.info("ping received");
        return Map.of(
                "service", service,
                "status", "UP",
                "correlationId", String.valueOf(MDC.get(CorrelationId.MDC_KEY)),
                "time", Instant.now().toString());
    }
}
