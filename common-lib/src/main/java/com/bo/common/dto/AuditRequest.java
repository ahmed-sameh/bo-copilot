package com.bo.common.dto;


import com.bo.common.enums.AuditActionType;
import com.bo.common.enums.RequestStatus;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record AuditRequest(
        String requestId,
        String userName,
        String userId,
        AuditActionType action,
        RequestStatus status,
        JsonNode requestDetails,
        Instant issuedTime
) {}