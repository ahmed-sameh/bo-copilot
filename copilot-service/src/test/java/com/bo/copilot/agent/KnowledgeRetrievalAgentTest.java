package com.bo.copilot.agent;

import com.bo.copilot.client.KnowledgeClient;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.llm.RunContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** Agent 1: one knowledge search with the configured topK. */
class KnowledgeRetrievalAgentTest {

    private final KnowledgeClient client = mock(KnowledgeClient.class);
    private final CopilotProperties properties = new CopilotProperties(5, 0.3, 3, 30, 0.0, 0.0);
    private final KnowledgeRetrievalAgent agent = new KnowledgeRetrievalAgent(client, properties);
    private final RunContext ctx = new RunContext("maker1", "token", "corr-1");

    @Test
    void searchesOnceWithConfiguredTopK() {
        SearchHit hit = new SearchHit(1L, 2L, "Lost card", "03-lost-stolen-card.md", "Steps", null, "Block the card", 0.9, 0.8);
        when(client.search(new KnowledgeClient.SearchQuery("lost card", 5)))
                .thenReturn(new KnowledgeClient.SearchResult("lost card", List.of(hit), 0.8));

        RetrievalResult result = agent.retrieve("lost card", ctx);

        assertThat(result.query()).isEqualTo("lost card");
        assertThat(result.hits()).containsExactly(hit);
        assertThat(result.bestSemanticScore()).isEqualTo(0.8);
        assertThat(result.isEmpty()).isFalse();
        verify(client, times(1)).search(any());
    }

    @Test
    void noHitsGivesEmptyResult() {
        when(client.search(any())).thenReturn(new KnowledgeClient.SearchResult("x", List.of(), 0.0));
        assertThat(agent.retrieve("x", ctx).isEmpty()).isTrue();
    }
}
