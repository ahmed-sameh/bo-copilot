package com.bo.knowledge.dto;

/**
 * One retrieved chunk with everything needed for a citation.
 * score = the score from the search that found it (cosine similarity, ts_rank, or the fused RRF score).
 * semanticScore = cosine similarity, kept so copilot-service can decide "is the evidence strong enough?".
 */
public record SearchHit(
        Long chunkId,
        Long documentId,
        String documentTitle,
        String fileName,
        String section,
        Integer pageNumber,
        String content,
        double score,
        double semanticScore) {

    public SearchHit withScores(double newScore, double newSemanticScore) {
        return new SearchHit(chunkId, documentId, documentTitle, fileName, section, pageNumber, content,
                newScore, newSemanticScore);
    }
}
