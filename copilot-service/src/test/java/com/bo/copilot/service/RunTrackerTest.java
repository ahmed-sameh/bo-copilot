package com.bo.copilot.service;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.repository.CopilotRunRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** One row per copilot call with tokens and estimated cost. */
class RunTrackerTest {

    private final CopilotRunRepository repository = mock(CopilotRunRepository.class);
    // USD per 1K tokens: prompt 0.001, completion 0.002
    private final RunTracker tracker = new RunTracker(repository, new CopilotProperties(5, 0.55, 2, 10, 0.001, 0.002));

    @Test
    void savesTokensCostAndOutcome() {
        RunContext ctx = new RunContext("maker1", "Bearer x", "corr-42");
        ctx.addUsage(1000, 500);
        ctx.addUsage(1000, 500);
        ctx.addStep("retrieval#1 OK 10ms");
        CopilotResponse refused = new CopilotResponse(ctx.getRunId(), "ASK", true, null, "no evidence", List.of(), null, null);

        tracker.save(ctx, "share price?", refused);

        ArgumentCaptor<CopilotRun> run = ArgumentCaptor.forClass(CopilotRun.class);
        verify(repository).save(run.capture());
        assertThat(run.getValue().getPromptTokens()).isEqualTo(2000);
        assertThat(run.getValue().getCompletionTokens()).isEqualTo(1000);
        assertThat(run.getValue().getLlmCalls()).isEqualTo(2);
        // 2000/1000*0.001 + 1000/1000*0.002 = 0.004
        assertThat(run.getValue().getEstimatedCostUsd()).isEqualByComparingTo(new BigDecimal("0.004"));
        assertThat(run.getValue().getOutcome()).isEqualTo("REFUSED");
        assertThat(run.getValue().getCorrelationId()).isEqualTo("corr-42");
        assertThat(run.getValue().getSteps()).isEqualTo("retrieval#1 OK 10ms");
    }
}
