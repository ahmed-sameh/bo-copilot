package com.bo.copilot.client;

import com.bo.common.dto.ApiResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/**
 * Talks to request-service. The ONLY tool of the Request Preparation Agent, and it can only CREATE.
 * It sends the employee's own JWT, so the draft belongs to the employee, and request-service always
 * saves new requests as DRAFT. The agent has no way to submit or approve: the supervisor gate stays intact.
 */
@FeignClient(name = "request-service")
public interface RequestClient {

    @PostMapping("/api/requests")
    ApiResponse<JsonNode> createDraft(@RequestHeader(HttpHeaders.AUTHORIZATION) String bearerToken,
                                      @RequestBody Map<String, Object> body);
}
