package com.bo.copilot.service;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.repository.CopilotRunRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

/** Saves one row per copilot call (tokens, estimated cost, outcome, steps) and reads the run history. */
@Slf4j
@Service
@RequiredArgsConstructor
public class RunTracker {

    private final CopilotRunRepository repository;
    private final CopilotProperties properties;

    public void save(RunContext ctx, String question, CopilotResponse response) {
        double cost = ctx.getPromptTokens() / 1000.0 * properties.promptPricePer1k()
                + ctx.getCompletionTokens() / 1000.0 * properties.completionPricePer1k();
        CopilotRun run = CopilotRun.builder()
                .runId(ctx.getRunId())
                .correlationId(ctx.getCorrelationId())
                .username(ctx.getUsername())
                .mode(response.mode())
                .question(question)
                .outcome(response.refused() ? "REFUSED" : "ANSWERED")
                .promptTokens(ctx.getPromptTokens())
                .completionTokens(ctx.getCompletionTokens())
                .llmCalls(ctx.getLlmCalls())
                .estimatedCostUsd(BigDecimal.valueOf(cost).setScale(6, RoundingMode.HALF_UP))
                .durationMs(System.currentTimeMillis() - ctx.getStartedAt())
                .steps(String.join(" > ", ctx.getSteps()))
                .createdAt(Instant.now())
                .build();
        repository.save(run);
        log.info("copilot run saved outcome={} promptTokens={} completionTokens={} costUsd={}",
                run.getOutcome(), run.getPromptTokens(), run.getCompletionTokens(), run.getEstimatedCostUsd());
    }

    /** The latest 50 runs of one user. */
    public List<CopilotRun> findByUser(String username) {
        return repository.findTop50ByUsernameOrderByCreatedAtDesc(username);
    }

    /** The latest 100 runs of everyone. */
    public List<CopilotRun> findAll() {
        return repository.findTop100ByOrderByCreatedAtDesc();
    }
}
