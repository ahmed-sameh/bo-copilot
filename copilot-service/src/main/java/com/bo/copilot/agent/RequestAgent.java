package com.bo.copilot.agent;

import com.bo.common.dto.ApiResponse;
import com.bo.copilot.client.RequestClient;
import com.bo.copilot.dto.ChatTurn;
import com.bo.copilot.dto.RequestDraft;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.LlmReply;
import com.bo.copilot.llm.Prompts;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AGENT 3 - Request agent.
 * Job:        turn the employee's message into a service-request DRAFT.
 * Tools:      the LLM (extract fields as JSON), findMissingFields (validation) and
 *             RequestClient.createDraft (the WRITE tool: it can only create a DRAFT, never submit or approve).
 * Input:      the message + chat history.   Output: RequestDraft (typed record).
 * Stops:      after one extraction, one validation and at most one save.
 * The copilot can never submit or approve: the employee and the supervisor still do that.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RequestAgent {

    private static final Set<String> CATEGORIES =
            Set.of("CARD_SERVICE_INQUIRY", "ACCOUNT_SERVICE_INQUIRY", "LOAN_SERVICE_INQUIRY");
    private static final int MAX_HISTORY = 6;   // only the last 6 chat messages go to the model

    private final LlmClient llm;
    private final RequestClient requestClient;

    /** Returns the draft, or null if something failed (the answer is still returned without a draft). */
    public RequestDraft prepare(String message, List<ChatTurn> history, String bearerToken, CopilotRun run) {
        try {
            LlmReply reply = llm.chat(Prompts.REQUEST_PREPARATION, withHistory(message, history));
            run.addUsage(reply);
            RequestDraft draft = llm.parseJson(reply.text(), RequestDraft.class);

            List<String> missing = findMissingFields(draft);
            if (!missing.isEmpty()) {
                return draft.withResult(missing, null);      // the employee must give the missing fields
            }
            ApiResponse<JsonNode> saved = requestClient.createDraft(bearerToken, toRequestBody(draft));
            JsonNode data = saved.getData();
            String id = data != null && data.hasNonNull("id") ? data.get("id").asText() : null;
            return draft.withResult(List.of(), id);
        } catch (Exception e) {
            log.warn("Request draft failed: {}", e.getMessage());
            return null;
        }
    }

    /** The text shown in the chat when we return a draft instead of an answer. */
    public static String message(RequestDraft draft) {
        if (draft.requestId() != null) {
            return "I prepared the request and saved it as a DRAFT (id " + draft.requestId()
                    + "). Please review it and submit it yourself.";
        }
        if (draft.missingFields() == null || draft.missingFields().isEmpty()) {
            return "I sent the request to request-service but it did not return an id, please check your drafts.";
        }
        return "I could not save the request yet. Missing information: " + String.join(", ", draft.missingFields());
    }

    /** Puts the last chat messages before the new one, so "another one with nid X" reuses the previous request. */
    static String withHistory(String message, List<ChatTurn> history) {
        if (history == null || history.isEmpty()) {
            return message;
        }
        List<ChatTurn> last = history.subList(Math.max(0, history.size() - MAX_HISTORY), history.size());
        StringBuilder sb = new StringBuilder("PREVIOUS CONVERSATION:\n");
        for (ChatTurn turn : last) {
            String text = turn.text() == null ? "" : turn.text();
            if (text.length() > 500) text = text.substring(0, 500);
            sb.append("assistant".equals(turn.role()) ? "Copilot: " : "Employee: ").append(text).append("\n");
        }
        sb.append("\nNEW MESSAGE:\n").append(message);
        return sb.toString();
    }

    /** Same rules as request-service's validator. */
    static List<String> findMissingFields(RequestDraft d) {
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
