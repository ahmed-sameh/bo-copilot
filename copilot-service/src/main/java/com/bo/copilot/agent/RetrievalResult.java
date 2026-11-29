package com.bo.copilot.agent;

import com.bo.copilot.dto.SearchHit;

import java.util.List;

/** Output of the Knowledge Retrieval Agent. */
public record RetrievalResult(String query, List<SearchHit> hits, double bestSemanticScore) {

    public boolean isEmpty() {
        return hits == null || hits.isEmpty();
    }
}
