package com.bo.copilot.agent;

import com.bo.common.dto.ApiResponse;
import com.bo.copilot.client.RequestClient;
import com.bo.copilot.dto.ChatTurn;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.Prompts;
import com.bo.copilot.llm.RunContext;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AGENT 3 - Request Preparation.
 * Responsibility: turn the employee's message into a structured service-request draft.
 * Tools:          the LLM (to extract fields) and RequestClient.createDraft (create only, never submit/approve).
 * Terminates:     after one extraction + one validation (+ one save when the draft is complete).
 * The validation rules are the same as request-service's ServiceRequestValidator.
 */
@Component
@RequiredArgsConstructor
public class RequestPreparationAgent {

    private static final Set<String> CATEGORIES =
            Set.of("CARD_SERVICE_INQUIRY", "ACCOUNT_SERVICE_INQUIRY", "LOAN_SERVICE_INQUIRY");

    private static final int MAX_HISTORY = 6;   // only the last 6 messages are sent to the model

    private final LlmClient llm;
    private final RequestClient requestClient;

    public RequestDraft prepare(String employeeMessage, List<ChatTurn> history, RunContext ctx) {
        String userPrompt = withHistory(employeeMessage, history);
        RequestDraft draft = llm.chatForJson(Prompts.REQUEST_PREPARATION, userPrompt, RequestDraft.class, ctx);

        List<String> missing = findMissingFields(draft);
        if (!missing.isEmpty()) {
            return draft.withValidation(missing, null);         // employee must complete it first
        }

        ApiResponse<JsonNode> saved = requestClient.createDraft(ctx.getBearerToken(), toRequestBody(draft));
        String id = saved.getData() != null && saved.getData().hasNonNull("id") ? saved.getData().get("id").asText() : null;
        return draft.withValidation(List.of(), id);
    }

    /**
     * Puts the last few chat messages before the new message, so "make another one with nid X"
     * can reuse the category and fields of the previous request.
     */
    static String withHistory(String employeeMessage, List<ChatTurn> history) {
        if (history == null || history.isEmpty()) {
            return employeeMessage;
        }
        List<ChatTurn> last = history.subList(Math.max(0, history.size() - MAX_HISTORY), history.size());
        StringBuilder sb = new StringBuilder("PREVIOUS CONVERSATION:\n");
        for (ChatTurn turn : last) {
            String text = turn.text() == null ? "" : turn.text();
            if (text.length() > 500) text = text.substring(0, 500);
            sb.append("assistant".equals(turn.role()) ? "Copilot: " : "Employee: ").append(text).append("\n");
        }
        sb.append("\nNEW MESSAGE:\n").append(employeeMessage);
        return sb.toString();
    }

    List<String> findMissingFields(RequestDraft d) {
        List<String> missing = new ArrayList<>();
        if (d.category() == null || !CATEGORIES.contains(d.category())) {
            missing.add("category");
            return missing;
        }
        if (d.nid() == null || !d.nid().trim().matches("\\d{14}")) {
            missing.add("nid (14 digits)");
        }
        switch (d.category()) {
            case "CARD_SERVICE_INQUIRY" -> requirePositive(d.accountNumber(), "accountNumber", missing);
            case "ACCOUNT_SERVICE_INQUIRY" -> {
                if (d.customerName() == null || d.customerName().isBlank()) missing.add("customerName");
            }
            case "LOAN_SERVICE_INQUIRY" -> {
                requirePositive(d.accountNumber(), "accountNumber", missing);
                requirePositive(d.commercialRegisterNumber(), "commercialRegisterNumber", missing);
            }
            default -> missing.add("category");
        }
        return missing;
    }

    private static void requirePositive(Long value, String field, List<String> missing) {
        if (value == null || value <= 0) missing.add(field);
    }

    private static Map<String, Object> toRequestBody(RequestDraft d) {
        Map<String, Object> body = new HashMap<>();
        body.put("category", d.category());
        body.put("nid", d.nid().trim());
        body.put("accountNumber", d.accountNumber());
        body.put("customerName", d.customerName());
        body.put("commercialRegisterNumber", d.commercialRegisterNumber());
        return body;                 // no "status": request-service always creates DRAFT
    }
}
