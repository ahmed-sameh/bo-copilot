package com.bo.copilot.entity;

import com.bo.copilot.llm.LlmReply;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One row per copilot question: who asked, what happened, tokens and estimated cost. */
@Entity
@Table(name = "copilot_runs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CopilotRun {

    @Id
    private UUID runId;
    private String correlationId;
    private String username;
    private String mode;
    private String question;
    private String outcome;
    private int promptTokens;
    private int completionTokens;
    private int llmCalls;
    @Column(name = "estimated_cost_usd")
    private BigDecimal estimatedCostUsd;
    private long durationMs;
    private String steps;
    private Instant createdAt;

    /** Called after every model call, so the run row knows the total tokens of this question. */
    public void addUsage(LlmReply reply) {
        promptTokens += reply.promptTokens();
        completionTokens += reply.completionTokens();
        llmCalls++;
    }

    /** Adds one line to the agent trace, e.g. "retrieval#1 OK 120ms > answer#1 OK 3400ms". */
    public void addStep(String step) {
        steps = (steps == null || steps.isEmpty()) ? step : steps + " > " + step;
    }
}
