package com.bo.copilot.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CopilotResponse(
        UUID runId,
        String mode,                 // ASK | ASSIST
        boolean refused,
        String answer,
        String refusalReason,
        List<Citation> citations,
        List<String> missingInformation,
        RequestDraft requestDraft) {
}
