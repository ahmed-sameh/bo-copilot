package com.bo.copilot.agent;

import com.bo.copilot.dto.Citation;

import java.util.List;

/** Output of the Answer agent: a cited answer, or a refusal with its reason. */
public record AnswerResult(boolean refused, String answer, String refusalReason, List<Citation> citations) {

    public static AnswerResult refusal(String reason) {
        return new AnswerResult(true, null, reason, List.of());
    }
}
