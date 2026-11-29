package com.bo.copilot.agent;

import com.bo.copilot.client.RequestClient;
import com.bo.copilot.llm.LlmClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RequestPreparationAgentTest {

    private final RequestPreparationAgent agent =
            new RequestPreparationAgent(mock(LlmClient.class), mock(RequestClient.class));

    @Test
    void completeCardRequestHasNoMissingFields() {
        RequestDraft d = new RequestDraft("CARD_SERVICE_INQUIRY", "29001011234567", 123456L, null, null, "x", null, null);
        assertThat(agent.findMissingFields(d)).isEmpty();
    }

    @Test
    void loanRequestNeedsCommercialRegister() {
        RequestDraft d = new RequestDraft("LOAN_SERVICE_INQUIRY", "29001011234567", 123456L, null, null, "x", null, null);
        assertThat(agent.findMissingFields(d)).containsExactly("commercialRegisterNumber");
    }

    @Test
    void shortNationalIdIsRejected() {
        RequestDraft d = new RequestDraft("ACCOUNT_SERVICE_INQUIRY", "12345", null, "Mona Ali", null, "x", null, null);
        assertThat(agent.findMissingFields(d)).containsExactly("nid (14 digits)");
    }
}
