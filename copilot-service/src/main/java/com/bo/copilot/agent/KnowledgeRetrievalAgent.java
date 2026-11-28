package com.bo.copilot.agent;

import com.bo.copilot.client.KnowledgeClient;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.llm.RunContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * AGENT 1 - Knowledge Retrieval.
 * Responsibility: find the passages (and their citations) that relate to the query.
 * Tools:          KnowledgeClient.search only. No LLM, no request-service.
 * Terminates:     after one search call.
 */
@Component
@RequiredArgsConstructor
public class KnowledgeRetrievalAgent {

    private final KnowledgeClient knowledgeClient;
    private final CopilotProperties properties;

    public RetrievalResult retrieve(String query, RunContext ctx) {
        KnowledgeClient.SearchResult result =
                knowledgeClient.search(new KnowledgeClient.SearchQuery(query, properties.topK()));
        return new RetrievalResult(query, result.hits(), result.bestSemanticScore());
    }
}
