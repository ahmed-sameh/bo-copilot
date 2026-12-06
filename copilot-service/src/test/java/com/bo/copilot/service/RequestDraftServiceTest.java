package com.bo.copilot.service;

import com.bo.common.dto.ApiResponse;
import com.bo.copilot.client.RequestClient;
import com.bo.copilot.dto.ChatTurn;
import com.bo.copilot.dto.RequestDraft;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.LlmReply;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RequestDraftServiceTest {

    private final LlmClient llm = mock(LlmClient.class);
    private final RequestClient requestClient = mock(RequestClient.class);
    private final RequestDraftService service = new RequestDraftService(llm, requestClient);

    private static RequestDraft draft(String category, String nid, Long account, String name, Long cr) {
        return new RequestDraft(category, nid, account, name, cr, "summary", null, null);
    }

    @Test
    void savesACompleteDraftInRequestService() throws Exception {
        RequestDraft extracted = draft("CARD_SERVICE_INQUIRY", "12345678901234", 1001L, null, null);
        when(llm.chat(anyString(), anyString())).thenReturn(new LlmReply("{json}", 10, 5));
        when(llm.parseJson("{json}", RequestDraft.class)).thenReturn(extracted);
        JsonNode saved = new ObjectMapper().readTree("{\"id\":\"42\"}");
        ApiResponse<JsonNode> apiResponse = ApiResponse.<JsonNode>builder().data(saved).build();
        when(requestClient.createDraft(eq("Bearer x"), anyMap())).thenReturn(apiResponse);
        CopilotRun run = new CopilotRun();

        RequestDraft result = service.prepare("replace card", null, "Bearer x", run);

        assertThat(result.requestId()).isEqualTo("42");
        assertThat(run.getLlmCalls()).isEqualTo(1);
    }

    @Test
    void doesNotSaveAnIncompleteDraft() {
        when(llm.chat(anyString(), anyString())).thenReturn(new LlmReply("{json}", 10, 5));
        when(llm.parseJson("{json}", RequestDraft.class))
                .thenReturn(draft("CARD_SERVICE_INQUIRY", "123", null, null, null));

        RequestDraft result = service.prepare("replace card", null, "Bearer x", new CopilotRun());

        assertThat(result.missingFields()).containsExactly("nid (14 digits)", "accountNumber");
        verifyNoInteractions(requestClient);
    }

    @Test
    void returnsNullWhenTheModelFails() {
        when(llm.chat(anyString(), anyString())).thenThrow(new RuntimeException("down"));
        assertThat(service.prepare("x", null, "Bearer x", new CopilotRun())).isNull();
    }

    @Test
    void checksFieldsPerCategory() {
        assertThat(RequestDraftService.findMissingFields(draft("UNKNOWN", null, null, null, null)))
                .containsExactly("category");
        assertThat(RequestDraftService.findMissingFields(
                draft("ACCOUNT_SERVICE_INQUIRY", "12345678901234", null, " ", null)))
                .containsExactly("customerName");
        assertThat(RequestDraftService.findMissingFields(
                draft("LOAN_SERVICE_INQUIRY", "12345678901234", 5L, null, null)))
                .containsExactly("commercialRegisterNumber");
    }

    @Test
    void addsOnlyTheLastSixMessagesOfHistory() {
        List<ChatTurn> history = List.of(
                new ChatTurn("user", "m1"), new ChatTurn("assistant", "m2"), new ChatTurn("user", "m3"),
                new ChatTurn("assistant", "m4"), new ChatTurn("user", "m5"), new ChatTurn("assistant", "m6"),
                new ChatTurn("user", "m7"));

        String prompt = RequestDraftService.withHistory("new one", history);

        assertThat(prompt).doesNotContain("m1").contains("Employee: m7").endsWith("NEW MESSAGE:\nnew one");
        assertThat(RequestDraftService.withHistory("hi", null)).isEqualTo("hi");
    }
}
