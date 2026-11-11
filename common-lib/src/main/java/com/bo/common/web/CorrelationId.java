package com.bo.common.web;

/** Header and MDC key used to trace one user request across every service. */
public final class CorrelationId {
    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private CorrelationId() {}
}
