package com.bo.copilot.agent;

import com.bo.copilot.client.KnowledgeClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * AGENT 1 - Retrieval agent.
 * Job:    find the document passages closest to the question.
 * Tool:   KnowledgeClient.search (hybrid search in knowledge-service). No LLM, no writing.
 * Input:  question + how many passages.   Output: RetrievalResult (typed record).
 * Stops:  after one search call.
 */
@Component
@RequiredArgsConstructor
public class RetrievalAgent {

    private final KnowledgeClient knowledgeClient;

    public RetrievalResult retrieve(String question, int topK) {
        KnowledgeClient.SearchResult result = knowledgeClient.search(new KnowledgeClient.SearchQuery(question, topK));
        return new RetrievalResult(result.hits(), result.bestSemanticScore());
    }
}
