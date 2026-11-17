package com.bo.audit.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record AuditRequest(
        @NotBlank String requestId,
        @NotBlank String userName,
        @NotBlank String userId,
        @NotBlank String action,
        JsonNode request,
        Instant issuedTime
) {}