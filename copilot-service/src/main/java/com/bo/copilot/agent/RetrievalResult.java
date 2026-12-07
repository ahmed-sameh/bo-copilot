package com.bo.copilot.agent;

import com.bo.copilot.dto.SearchHit;

import java.util.List;

/** Output of the Retrieval agent: the passages it found and the best similarity score. */
public record RetrievalResult(List<SearchHit> hits, double bestScore) {

    public boolean isEmpty() {
        return hits == null || hits.isEmpty();
    }
}
