package com.bo.copilot.service;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.orchestrator.CopilotOrchestrator;
import com.bo.copilot.repository.CopilotRunRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Entry point used by the controller:
 *   1. start a CopilotRun (history row)
 *   2. let the CopilotOrchestrator run the agents
 *   3. save the run with tokens, cost, outcome and the agent trace
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CopilotService {

    private final CopilotOrchestrator orchestrator;
    private final CopilotRunRepository runRepository;
    private final CopilotProperties properties;

    /** POST /api/copilot/ask : question -> cited answer (no request draft). */
    public CopilotResponse ask(AskRequest request, String username) {
        AskRequest answerOnly = new AskRequest(request.question(), false, request.history());
        return handle("ASK", answerOnly, username, null);
    }

    /** POST /api/copilot/assist : answer, and a request draft when prepareRequest is true. */
    public CopilotResponse assist(AskRequest request, String username, String bearerToken) {
        return handle("ASSIST", request, username, bearerToken);
    }

    private CopilotResponse handle(String mode, AskRequest request, String username, String bearerToken) {
        CopilotRun run = CopilotRun.builder()
                .runId(UUID.randomUUID())
                .mode(mode)
                .question(request.question())
                .username(username)
                .createdAt(Instant.now())
                .build();

        CopilotResponse response = orchestrator.run(request, bearerToken, run);

        double cost = run.getPromptTokens() / 1000.0 * properties.promptPricePer1k()
                + run.getCompletionTokens() / 1000.0 * properties.completionPricePer1k();
        run.setOutcome(response.refused() ? "REFUSED" : "ANSWERED");
        run.setEstimatedCostUsd(BigDecimal.valueOf(cost).setScale(6, RoundingMode.HALF_UP));
        run.setDurationMs(Instant.now().toEpochMilli() - run.getCreatedAt().toEpochMilli());
        runRepository.save(run);
        log.info("copilot run={} mode={} outcome={} steps=[{}] tokens={}+{}", run.getRunId(), mode, run.getOutcome(),
                run.getSteps(), run.getPromptTokens(), run.getCompletionTokens());
        return response;
    }

    /** GET /api/copilot/runs/me : the latest 50 runs of one user. */
    public List<CopilotRun> myRuns(String username) {
        return runRepository.findTop50ByUsernameOrderByCreatedAtDesc(username);
    }

    /** GET /api/copilot/runs : the latest 100 runs of everyone (supervisors). */
    public List<CopilotRun> allRuns() {
        return runRepository.findTop100ByOrderByCreatedAtDesc();
    }
}
