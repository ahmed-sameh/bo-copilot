package com.bo.copilot.controller;

import com.bo.common.dto.ApiResponse;
import com.bo.common.security.jwt.JwtUser;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.orchestrator.CopilotOrchestrator;
import com.bo.copilot.repository.CopilotRunRepository;
import com.bo.copilot.service.RunTracker;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.function.Function;

@RestController
@RequestMapping("/api/copilot")
@RequiredArgsConstructor
public class CopilotController {

    private final CopilotOrchestrator orchestrator;
    private final RunTracker runTracker;
    private final CopilotRunRepository runRepository;

    /** Simple mode: retrieve + grounded answer (no agents). */
    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<CopilotResponse>> ask(
            @Valid @RequestBody AskRequest request,
            @AuthenticationPrincipal JwtUser user,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        return run(request, user, authorization, correlationId,
                ctx -> orchestrator.simpleAnswer(request.question(), ctx, "ASK"));
    }

    /** Multi-agent mode: retrieval -> validation -> answer (-> request draft). */
    @PostMapping("/assist")
    public ResponseEntity<ApiResponse<CopilotResponse>> assist(
            @Valid @RequestBody AskRequest request,
            @AuthenticationPrincipal JwtUser user,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        return run(request, user, authorization, correlationId,
                ctx -> orchestrator.assist(request.question(), request.prepareRequest(), request.history(), ctx));
    }

    /** My own copilot history. */
    @GetMapping("/runs/me")
    public ResponseEntity<ApiResponse<List<CopilotRun>>> myRuns(@AuthenticationPrincipal JwtUser user) {
        return ResponseEntity.ok(ApiResponse.successList(
                runRepository.findTop50ByUsernameOrderByCreatedAtDesc(user.username()), "Runs fetched"));
    }

    /** Everyone's runs with tokens and cost: supervisors only. */
    @GetMapping("/runs")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<ApiResponse<List<CopilotRun>>> allRuns() {
        return ResponseEntity.ok(ApiResponse.successList(runRepository.findTop100ByOrderByCreatedAtDesc(),
                "Runs fetched"));
    }

    private ResponseEntity<ApiResponse<CopilotResponse>> run(AskRequest request, JwtUser user, String authorization,
                                                             String correlationId,
                                                             Function<RunContext, CopilotResponse> work) {
        RunContext ctx = new RunContext(user.username(), authorization, correlationId);
        MDC.put("runId", ctx.getRunId().toString());
        if (correlationId != null) MDC.put("correlationId", correlationId);
        try {
            CopilotResponse response = work.apply(ctx);
            runTracker.save(ctx, request.question(), response);
            String message = response.refused() ? "Copilot refused: not enough evidence" : "Answer generated";
            return ResponseEntity.ok(ApiResponse.success(response, message));
        } finally {
            MDC.remove("runId");
            MDC.remove("correlationId");
        }
    }
}
