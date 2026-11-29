package com.bo.knowledge.retrieval;

import com.bo.knowledge.dto.SearchHit;
import com.bo.knowledge.dto.SearchResponse;
import com.bo.knowledge.ingestion.EmbeddingStage;
import com.bo.knowledge.repository.ChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Hybrid search = semantic search + keyword search, combined with Reciprocal Rank Fusion (RRF).
 *
 * RRF (our documented ranking method):
 *     score(chunk) = sum over both lists of  1 / (K + rank)      with K = 60, rank starting at 1
 * A chunk found by both searches gets two contributions, so it rises to the top.
 * RRF only uses positions, so we never have to compare a cosine score with a ts_rank score.
 */
@Service
@RequiredArgsConstructor
public class HybridRetrievalService {

    private static final int RRF_K = 60;
    private static final int CANDIDATES = 20;     // how many results each search returns before fusion

    private final EmbeddingStage embedder;
    private final ChunkRepository chunkRepository;

    public SearchResponse search(String query, int topK) {
        List<SearchHit> semantic = chunkRepository.semanticSearch(embedder.embed(query), CANDIDATES);
        List<SearchHit> keyword = chunkRepository.keywordSearch(query, CANDIDATES);

        Map<Long, Double> rrfScore = new HashMap<>();
        Map<Long, SearchHit> byId = new HashMap<>();
        Map<Long, Double> cosine = new HashMap<>();

        for (int i = 0; i < semantic.size(); i++) {
            SearchHit hit = semantic.get(i);
            rrfScore.merge(hit.chunkId(), 1.0 / (RRF_K + i + 1), Double::sum);
            byId.put(hit.chunkId(), hit);
            cosine.put(hit.chunkId(), hit.score());
        }
        for (int i = 0; i < keyword.size(); i++) {
            SearchHit hit = keyword.get(i);
            rrfScore.merge(hit.chunkId(), 1.0 / (RRF_K + i + 1), Double::sum);
            byId.putIfAbsent(hit.chunkId(), hit);
        }

        List<SearchHit> fused = rrfScore.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(topK)
                .map(e -> byId.get(e.getKey()).withScores(e.getValue(), cosine.getOrDefault(e.getKey(), 0.0)))
                .toList();

        double best = fused.stream().mapToDouble(SearchHit::semanticScore).max().orElse(0.0);
        return new SearchResponse(query, fused, best);
    }
}
