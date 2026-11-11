package com.bo.common.feign;

import com.bo.common.web.CorrelationId;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Every Feign call forwards the caller's JWT and the correlation ID, so a downstream service
 * sees the same user (no extra power for internal calls) and logs the same trace ID.
 */
@AutoConfiguration
@ConditionalOnClass(RequestInterceptor.class)
public class FeignForwardingAutoConfiguration {

    @Bean
    public RequestInterceptor forwardAuthAndCorrelationId() {
        return template -> {
            String correlationId = MDC.get(CorrelationId.MDC_KEY);
            if (correlationId != null) {
                template.header(CorrelationId.HEADER, correlationId);
            }
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest request = attrs.getRequest();
                String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (auth != null) {
                    template.header(HttpHeaders.AUTHORIZATION, auth);
                }
            }
        };
    }
}
