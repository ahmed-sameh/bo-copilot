package com.bo.copilot.orchestrator;

import com.bo.copilot.agent.AnswerAgent;
import com.bo.copilot.agent.AnswerResult;
import com.bo.copilot.agent.RequestAgent;
import com.bo.copilot.agent.RetrievalAgent;
import com.bo.copilot.agent.RetrievalResult;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.Citation;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.dto.RequestDraft;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.Prompts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CopilotOrchestratorTest {

    private final RetrievalAgent retrievalAgent = mock(RetrievalAgent.class);
    private final AnswerAgent answerAgent = mock(AnswerAgent.class);
    private final RequestAgent requestAgent = mock(RequestAgent.class);
    // max 2 rounds, 1 second timeout per agent step
    private final CopilotOrchestrator orchestrator = new CopilotOrchestrator(retrievalAgent, answerAgent, requestAgent,
            new CopilotProperties(5, 0.55, 2, 1, 0.001, 0.002));

    private static final RetrievalResult FOUND = new RetrievalResult(List.of(), 0.9);
    private static final AnswerResult ANSWERED = new AnswerResult(false, "50 EGP [1]", null,
            List.of(new Citation(1, "Debit Card Services", "cards.pdf", "Fees", 3, 10L)));

    private CopilotRun newRun() {
        return CopilotRun.builder().mode("ASSIST").build();
    }

    @Test
    void retrievesThenAnswersAndRecordsTheTrace() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenReturn(FOUND);
        when(answerAgent.answer(anyString(), any(), any())).thenReturn(ANSWERED);
        CopilotRun run = newRun();

        CopilotResponse response = orchestrator.run(new AskRequest("card fee?", false, null), null, run);

        assertThat(response.refused()).isFalse();
        assertThat(response.citations()).hasSize(1);
        assertThat(run.getSteps()).startsWith("retrieval#1 OK").contains("answer#1 OK");
        verifyNoInteractions(requestAgent);
    }

    @Test
    void secondRoundSearchesMorePassagesWhenEvidenceIsMissing() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenReturn(FOUND);
        when(answerAgent.answer(anyString(), any(), any()))
                .thenReturn(AnswerResult.refusal(Prompts.REFUSAL_TOKEN))
                .thenReturn(ANSWERED);

        CopilotResponse response = orchestrator.run(new AskRequest("q", false, null), null, newRun());

        assertThat(response.refused()).isFalse();
        verify(retrievalAgent).retrieve("q", 5);
        verify(retrievalAgent).retrieve("q", 10);
    }

    @Test
    void stopsAfterMaxRounds() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenReturn(FOUND);
        when(answerAgent.answer(anyString(), any(), any())).thenReturn(AnswerResult.refusal(Prompts.REFUSAL_TOKEN));

        CopilotResponse response = orchestrator.run(new AskRequest("q", false, null), null, newRun());

        assertThat(response.refused()).isTrue();
        assertThat(response.refusalReason()).contains("do not contain enough information");
        verify(retrievalAgent, times(2)).retrieve(anyString(), anyInt());
    }

    @Test
    void fallsBackToARefusalWhenAnAgentFails() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenThrow(new RuntimeException("knowledge-service down"));
        CopilotRun run = newRun();

        CopilotResponse response = orchestrator.run(new AskRequest("q", false, null), null, run);

        assertThat(response.refused()).isTrue();
        assertThat(response.refusalReason()).contains("not available");
        assertThat(run.getSteps()).contains("retrieval#1 FAILED");
    }

    @Test
    void fallsBackWhenAnAgentIsTooSlow() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenAnswer(inv -> {
            Thread.sleep(3000);          // longer than the 1 second timeout
            return FOUND;
        });

        CopilotResponse response = orchestrator.run(new AskRequest("q", false, null), null, newRun());

        assertThat(response.refused()).isTrue();
        assertThat(response.refusalReason()).contains("not available");
    }

    @Test
    void returnsTheDraftWhenThereIsNoPolicyAnswer() {
        when(retrievalAgent.retrieve(anyString(), anyInt())).thenReturn(new RetrievalResult(List.of(), 0.0));
        when(answerAgent.answer(anyString(), any(), any())).thenReturn(AnswerResult.refusal("No document passage is close enough"));
        RequestDraft draft = new RequestDraft("CARD_SERVICE_INQUIRY", "12345678901234", 1001L, null, null,
                "Replace lost card", List.of(), "42");
        when(requestAgent.prepare(anyString(), any(), eq("Bearer x"), any())).thenReturn(draft);

        CopilotResponse response = orchestrator.run(new AskRequest("replace card", true, null), "Bearer x", newRun());

        assertThat(response.refused()).isFalse();
        assertThat(response.requestDraft().requestId()).isEqualTo("42");
        assertThat(response.answer()).contains("DRAFT");
    }
}
