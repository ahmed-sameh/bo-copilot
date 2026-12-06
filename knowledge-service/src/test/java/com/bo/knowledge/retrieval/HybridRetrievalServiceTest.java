package com.bo.knowledge.retrieval;

import com.bo.knowledge.dto.SearchHit;
import com.bo.knowledge.dto.SearchResponse;
import com.bo.knowledge.ingestion.EmbeddingStage;
import com.bo.knowledge.repository.ChunkRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Reciprocal Rank Fusion of semantic + keyword results. */
class HybridRetrievalServiceTest {

    private final EmbeddingStage embedder = mock(EmbeddingStage.class);
    private final ChunkRepository chunks = mock(ChunkRepository.class);
    private final HybridRetrievalService service = new HybridRetrievalService(embedder, chunks);

    private static SearchHit hit(long id, double score) {
        return new SearchHit(id, 1L, "Doc", "doc.md", "Section", null, "text " + id, score, 0.0);
    }

    @Test
    void chunkFoundByBothSearchesRanksFirst() {
        when(embedder.embed("q")).thenReturn(new float[]{0.1f});
        when(chunks.semanticSearch(any(), anyInt())).thenReturn(List.of(hit(1, 0.90), hit(2, 0.80)));
        when(chunks.keywordSearch(eq("q"), anyInt())).thenReturn(List.of(hit(3, 0.5), hit(2, 0.4)));

        SearchResponse response = service.search("q", 5);

        // chunk 2 = 1/(60+2) + 1/(60+2), higher than chunk 1 = 1/(60+1) alone
        assertThat(response.hits()).extracting(SearchHit::chunkId).startsWith(2L);
        assertThat(response.hits()).hasSize(3);
    }

    @Test
    void cosineScoreIsKeptForTheRefusalThreshold() {
        when(embedder.embed("q")).thenReturn(new float[]{0.1f});
        when(chunks.semanticSearch(any(), anyInt())).thenReturn(List.of(hit(1, 0.72)));
        when(chunks.keywordSearch(any(), anyInt())).thenReturn(List.of(hit(9, 0.3)));

        SearchResponse response = service.search("q", 5);

        assertThat(response.bestSemanticScore()).isEqualTo(0.72);
        SearchHit keywordOnly = response.hits().stream().filter(h -> h.chunkId() == 9L).findFirst().orElseThrow();
        assertThat(keywordOnly.semanticScore()).isZero();
    }

    @Test
    void topKLimitsTheResultAndEmptySearchGivesZero() {
        when(embedder.embed(any())).thenReturn(new float[]{0.1f});
        when(chunks.semanticSearch(any(), anyInt())).thenReturn(List.of(hit(1, .9), hit(2, .8), hit(3, .7)));
        when(chunks.keywordSearch(any(), anyInt())).thenReturn(List.of());
        assertThat(service.search("q", 2).hits()).hasSize(2);

        when(chunks.semanticSearch(any(), anyInt())).thenReturn(List.of());
        SearchResponse empty = service.search("nothing", 5);
        assertThat(empty.hits()).isEmpty();
        assertThat(empty.bestSemanticScore()).isZero();
    }
}
