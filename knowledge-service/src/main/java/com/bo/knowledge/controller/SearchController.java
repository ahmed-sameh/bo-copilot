package com.bo.knowledge.controller;

import com.bo.knowledge.dto.SearchRequest;
import com.bo.knowledge.dto.SearchResponse;
import com.bo.knowledge.retrieval.HybridRetrievalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class SearchController {

    private final HybridRetrievalService retrievalService;

    /** Called by copilot-service through Feign. /internal/** is never routed by the gateway. */
    @PostMapping("/internal/retrieval/search")
    public SearchResponse internalSearch(@Valid @RequestBody SearchRequest request) {
        return retrievalService.search(request.query(), request.topKOrDefault());
    }

    /** Same search for a logged-in user (handy in Postman to debug retrieval). */
    @PostMapping("/api/documents/search")
    public SearchResponse search(@Valid @RequestBody SearchRequest request) {
        return retrievalService.search(request.query(), request.topKOrDefault());
    }
}
