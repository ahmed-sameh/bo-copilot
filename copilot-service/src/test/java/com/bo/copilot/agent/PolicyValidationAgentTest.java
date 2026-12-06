package com.bo.copilot.agent;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.RunContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** The refusal threshold is checked before the model is asked. */
class PolicyValidationAgentTest {

    private final LlmClient llm = mock(LlmClient.class);
    private final PolicyValidationAgent agent =
            new PolicyValidationAgent(llm, new CopilotProperties(5, 0.55, 2, 10, 0, 0));
    private final RunContext ctx = new RunContext("maker1", "Bearer x", "c-1");

    private static RetrievalResult retrieval(double bestScore) {
        SearchHit hit = new SearchHit(1L, 1L, "Fees", "fees.md", "Cards", null, "Fee is EGP 150", 0.03, bestScore);
        return new RetrievalResult("q", List.of(hit), bestScore);
    }

    @Test
    void weakEvidenceIsRefusedWithoutCallingTheModel() {
        ValidationResult result = agent.validate("share price?", retrieval(0.30), ctx);
        assertThat(result.sufficient()).isFalse();
        verifyNoInteractions(llm);
    }

    @Test
    void nothingRetrievedIsRefused() {
        assertThat(agent.validate("q", new RetrievalResult("q", List.of(), 0), ctx).sufficient()).isFalse();
        verifyNoInteractions(llm);
    }

    @Test
    void strongEvidenceIsCheckedByTheModel() {
        when(llm.chatForJson(any(), any(), eq(ValidationResult.class), any()))
                .thenReturn(new ValidationResult(true, List.of(), List.of(), "sources state the fee"));
        assertThat(agent.validate("card fee?", retrieval(0.80), ctx).sufficient()).isTrue();
        verify(llm).chatForJson(any(), any(), eq(ValidationResult.class), any());
    }
}
