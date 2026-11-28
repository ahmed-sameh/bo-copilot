package com.bo.copilot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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
}
