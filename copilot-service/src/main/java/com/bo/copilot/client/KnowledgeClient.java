package com.bo.copilot.client;

import com.bo.copilot.dto.SearchHit;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/** Talks to knowledge-service. This is the ONLY tool of the Knowledge Retrieval Agent. */
@FeignClient(name = "knowledge-service")
public interface KnowledgeClient {

    @PostMapping("/internal/retrieval/search")
    SearchResult search(@RequestBody SearchQuery query);

    record SearchQuery(String query, Integer topK) {
    }

    record SearchResult(String query, List<SearchHit> hits, double bestSemanticScore) {
    }
}
