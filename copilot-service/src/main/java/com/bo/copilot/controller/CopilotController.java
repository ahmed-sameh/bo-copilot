package com.bo.copilot.controller;

import com.bo.common.dto.ApiResponse;
import com.bo.common.security.jwt.JwtUser;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.service.CopilotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/copilot")
@RequiredArgsConstructor
public class CopilotController {

    private final CopilotService copilotService;

    /** Ask a question, get an answer with citations (or a refusal). */
    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<CopilotResponse>> ask(@Valid @RequestBody AskRequest request,
                                                            @AuthenticationPrincipal JwtUser user) {
        return ok(copilotService.ask(request, user.username()));
    }

    /** Same as ask, and can also prepare a service-request draft (prepareRequest = true). */
    @PostMapping("/assist")
    public ResponseEntity<ApiResponse<CopilotResponse>> assist(
            @Valid @RequestBody AskRequest request,
            @AuthenticationPrincipal JwtUser user,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ok(copilotService.assist(request, user.username(), authorization));
    }

    /** My own copilot history. */
    @GetMapping("/runs/me")
    public ResponseEntity<ApiResponse<List<CopilotRun>>> myRuns(@AuthenticationPrincipal JwtUser user) {
        return ResponseEntity.ok(ApiResponse.successList(copilotService.myRuns(user.username()), "Runs fetched"));
    }

    /** Everyone's runs with tokens and cost: supervisors only. */
    @GetMapping("/runs")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<ApiResponse<List<CopilotRun>>> allRuns() {
        return ResponseEntity.ok(ApiResponse.successList(copilotService.allRuns(), "Runs fetched"));
    }

    private static ResponseEntity<ApiResponse<CopilotResponse>> ok(CopilotResponse response) {
        String message = response.refused() ? "Copilot refused: not enough evidence" : "Answer generated";
        return ResponseEntity.ok(ApiResponse.success(response, message));
    }
}
