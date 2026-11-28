package com.bo.copilot.orchestrator;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.llm.RunContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Supplier;

/**
 * Runs one agent step with a timeout, logs it and records it in the RunContext.
 * If the step is too slow, it throws and the orchestrator falls back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StepRunner {

    private final CopilotProperties properties;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public <T> T run(String stepName, RunContext ctx, Supplier<T> step) {
        long start = System.currentTimeMillis();
        Map<String, String> mdc = MDC.getCopyOfContextMap();       // keep correlationId/runId in the logs
        Future<T> future = executor.submit(() -> {
            if (mdc != null) MDC.setContextMap(mdc);
            try {
                return step.get();
            } finally {
                MDC.clear();
            }
        });
        try {
            T result = future.get(properties.stepTimeoutSeconds(), TimeUnit.SECONDS);
            record(ctx, stepName, "OK", start);
            return result;
        } catch (TimeoutException e) {
            future.cancel(true);
            record(ctx, stepName, "TIMEOUT", start);
            throw new IllegalStateException("Step " + stepName + " timed out");
        } catch (ExecutionException e) {
            record(ctx, stepName, "ERROR", start);
            throw new IllegalStateException("Step " + stepName + " failed: " + e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }
    }

    private void record(RunContext ctx, String stepName, String status, long start) {
        long ms = System.currentTimeMillis() - start;
        ctx.addStep(stepName + " " + status + " " + ms + "ms");
        log.info("agent step={} status={} durationMs={}", stepName, status, ms);
    }
}
