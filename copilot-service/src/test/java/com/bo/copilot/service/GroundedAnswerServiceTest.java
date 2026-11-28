package com.bo.copilot.service;

import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.RunContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GroundedAnswerServiceTest {

    private final LlmClient llm = mock(LlmClient.class);
    private final GroundedAnswerService service = new GroundedAnswerService(llm);
    private final RunContext ctx = new RunContext("maker1", "Bearer x", "c-1");
    private final List<SearchHit> hits = List.of(
            new SearchHit(10L, 1L, "Debit Card Services", "01.pdf", "Page 5", 5, "Damaged card fee is EGP 50", 0.03, 0.8));

    @Test
    void citationsComeFromRetrievedMetadata() {
        when(llm.chat(any(), any(), any())).thenReturn("The fee is EGP 50 [1].");
        GroundedAnswerService.Answer answer = service.answer("fee?", hits, ctx);
        assertThat(answer.refused()).isFalse();
        assertThat(answer.citations()).singleElement()
                .satisfies(c -> {
                    assertThat(c.documentTitle()).isEqualTo("Debit Card Services");
                    assertThat(c.pageNumber()).isEqualTo(5);
                });
    }

    @Test
    void refusesWhenModelSaysNotEnoughEvidence() {
        when(llm.chat(any(), any(), any())).thenReturn("NOT_ENOUGH_EVIDENCE");
        assertThat(service.answer("weather?", hits, ctx).refused()).isTrue();
    }

    @Test
    void refusesAnswerWithoutAnyValidCitation() {
        when(llm.chat(any(), any(), any())).thenReturn("All fees are waived this month [7].");
        assertThat(service.answer("fees?", hits, ctx).refused()).isTrue();
    }

    @Test
    void refusesWithoutCallingModelWhenNothingRetrieved() {
        assertThat(service.answer("x", List.of(), ctx).refused()).isTrue();
    }
}
