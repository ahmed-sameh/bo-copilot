package com.bo.common.dto;

import com.bo.common.enums.AuditActionType;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditResponse {

    private Long id;
    private String requestId;
    private String userName;
    private String userId;
    private AuditActionType action;
    private Instant issuedTime;
    private JsonNode requestDetails;
}
