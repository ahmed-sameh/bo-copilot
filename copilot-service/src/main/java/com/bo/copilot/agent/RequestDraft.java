package com.bo.copilot.agent;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Output of the Request Preparation Agent.
 * requestId is set only when the draft was valid and saved in request-service (status DRAFT).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RequestDraft(
        String category,
        String nid,
        Long accountNumber,
        String customerName,
        Long commercialRegisterNumber,
        String summary,
        List<String> missingFields,
        String requestId) {

    public RequestDraft withValidation(List<String> missing, String savedId) {
        return new RequestDraft(category, nid, accountNumber, customerName, commercialRegisterNumber, summary,
                missing, savedId);
    }
}
