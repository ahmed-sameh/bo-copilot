package com.bo.copilot.orchestrator;

import com.bo.copilot.agent.*;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.Citation;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.service.GroundedAnswerService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** The orchestrator's control flow with every agent mocked (no LLM, no network). */
class CopilotOrchestratorTest {

    private final CopilotProperties props = new CopilotProperties(5, 0.55, 2, 5, 0, 0);
    private final KnowledgeRetrievalAgent retrieval = mock(KnowledgeRetrievalAgent.class);
    private final PolicyValidationAgent validation = mock(PolicyValidationAgent.class);
    private final RequestPreparationAgent preparation = mock(RequestPreparationAgent.class);
    private final GroundedAnswerService answers = mock(GroundedAnswerService.class);
    private final CopilotOrchestrator orchestrator = new CopilotOrchestrator(
            retrieval, validation, preparation, answers, new StepRunner(props), props);
    private final RunContext ctx = new RunContext("maker1", "Bearer x", "c-1");

    private final SearchHit hit = new SearchHit(10L, 1L, "Fees", "fees.md", "Cards", null, "Fee is EGP 150", 0.03, 0.8);
    private final RetrievalResult found = new RetrievalResult("q", List.of(hit), 0.8);

    @Test
    void sufficientEvidenceGivesACitedAnswer() {
        when(retrieval.retrieve(any(), any())).thenReturn(found);
        when(validation.validate(any(), any(), any())).thenReturn(new ValidationResult(true, List.of(), List.of(), "ok"));
        when(answers.answer(any(), any(), any())).thenReturn(new GroundedAnswerService.Answer(false, "EGP 150 [1]", null,
                List.of(Citation.of(1, hit))));

        CopilotResponse response = orchestrator.assist("card fee?", false, null, ctx);

        assertThat(response.mode()).isEqualTo("ASSIST");
        assertThat(response.refused()).isFalse();
        assertThat(response.citations()).singleElement().extracting(Citation::chunkId).isEqualTo(10L);
        assertThat(ctx.getSteps()).anyMatch(s -> s.startsWith("retrieval#1 OK"));
    }

    @Test
    void insufficientEvidenceIsRefusedAndStopsAtTheIterationLimit() {
        when(retrieval.retrieve(any(), any())).thenReturn(found);
        when(validation.validate(any(), any(), any()))
                .thenReturn(new ValidationResult(false, List.of("exact fee"), List.of(), "not stated"));

        CopilotResponse response = orchestrator.assist("card fee?", false, null, ctx);

        assertThat(response.refused()).isTrue();
        verify(retrieval, times(2)).retrieve(any(), any());          // max-iterations = 2
        verify(retrieval).retrieve(eq("card fee? exact fee"), any()); // second round searches for the missing fact
        verifyNoInteractions(answers);
    }

    @Test
    void agentFailureFallsBackToPlainAnswer() {
        when(validation.validate(any(), any(), any())).thenThrow(new IllegalStateException("bad JSON from model"));
        when(retrieval.retrieve(any(), any())).thenReturn(found);
        when(answers.answer(any(), any(), any())).thenReturn(new GroundedAnswerService.Answer(false, "EGP 150 [1]", null,
                List.of(Citation.of(1, hit))));

        CopilotResponse response = orchestrator.assist("card fee?", false, null, ctx);

        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.refused()).isFalse();
    }

    @Test
    void everythingDownGivesAPoliteRefusalNotAnError() {
        when(retrieval.retrieve(any(), any())).thenThrow(new RuntimeException("knowledge-service down"));

        CopilotResponse response = orchestrator.assist("card fee?", false, null, ctx);

        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.refused()).isTrue();
    }

    @Test
    void requestDraftIsReturnedEvenWhenNoPolicyAnswerExists() {
        when(retrieval.retrieve(any(), any())).thenReturn(found);
        when(validation.validate(any(), any(), any())).thenReturn(new ValidationResult(false, List.of(), List.of(), "no"));
        RequestDraft saved = new RequestDraft("CARD_SERVICE_INQUIRY", "29801011234567", 1002003004L, null, null,
                "card replacement", List.of(), "req-1");
        when(preparation.prepare(any(), any(), any())).thenReturn(saved);

        CopilotResponse response = orchestrator.assist("prepare a card replacement", true, null, ctx);

        assertThat(response.refused()).isFalse();
        assertThat(response.requestDraft().requestId()).isEqualTo("req-1");
        assertThat(response.answer()).contains("DRAFT");
    }

    @Test
    void simpleAnswerRefusesBelowThresholdWithoutTheModel() {
        when(retrieval.retrieve(any(), any())).thenReturn(new RetrievalResult("q", List.of(hit), 0.2));
        CopilotResponse response = orchestrator.simpleAnswer("share price?", ctx, "ASK");
        assertThat(response.refused()).isTrue();
        verifyNoInteractions(answers);
    }
}
