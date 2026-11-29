package com.bo.copilot.dto;

/** Same shape as knowledge-service's SearchHit (JSON in, record out). */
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
}
