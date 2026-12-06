package com.bo.copilot.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * A service-request draft that the model extracted from the employee's message.
 * requestId is set only when the draft was complete and saved in request-service (status DRAFT).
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

    public RequestDraft withResult(List<String> missing, String savedId) {
        return new RequestDraft(category, nid, accountNumber, customerName, commercialRegisterNumber, summary,
                missing, savedId);
    }
}
