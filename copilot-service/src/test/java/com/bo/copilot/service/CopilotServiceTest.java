package com.bo.copilot.service;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.LlmReply;
import com.bo.copilot.orchestrator.CopilotOrchestrator;
import com.bo.copilot.repository.CopilotRunRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CopilotServiceTest {

    private final CopilotOrchestrator orchestrator = mock(CopilotOrchestrator.class);
    private final CopilotRunRepository repository = mock(CopilotRunRepository.class);
    private final CopilotService service = new CopilotService(orchestrator, repository,
            new CopilotProperties(5, 0.55, 2, 5, 0.001, 0.002));

    @Test
    void savesTheRunWithTokensCostAndOutcome() {
        when(orchestrator.run(any(), any(), any())).thenAnswer(inv -> {
            CopilotRun run = inv.getArgument(2);
            run.addUsage(new LlmReply("answer", 1000, 1000));
            return new CopilotResponse(run.getRunId(), run.getMode(), false, "answer [1]", null, List.of(), null, null);
        });

        service.ask(new AskRequest("card fee?", true, null), "emp1");

        ArgumentCaptor<CopilotRun> saved = ArgumentCaptor.forClass(CopilotRun.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("emp1");
        assertThat(saved.getValue().getMode()).isEqualTo("ASK");
        assertThat(saved.getValue().getOutcome()).isEqualTo("ANSWERED");
        assertThat(saved.getValue().getEstimatedCostUsd()).isEqualByComparingTo("0.003");
    }

    @Test
    void askNeverPreparesARequest() {
        when(orchestrator.run(any(), any(), any())).thenReturn(
                new CopilotResponse(null, "ASK", true, null, "no", List.of(), null, null));

        service.ask(new AskRequest("q", true, null), "emp1");

        ArgumentCaptor<AskRequest> sent = ArgumentCaptor.forClass(AskRequest.class);
        verify(orchestrator).run(sent.capture(), isNull(), any());
        assertThat(sent.getValue().prepareRequest()).isFalse();
    }
}
