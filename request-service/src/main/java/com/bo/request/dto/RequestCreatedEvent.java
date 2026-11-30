package com.bo.request.dto;

import com.bo.common.enums.RequestStatus;
import com.bo.common.enums.AuditActionType;

import java.time.Instant;

public record RequestCreatedEvent(
        String requestId,
        RequestStatus status,
        Instant updatedAt,
        String createdBy,
        RequestDetails requestDetails,
        AuditActionType actionTaken
) {}