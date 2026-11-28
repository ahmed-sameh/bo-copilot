package com.bo.knowledge.dto;

import com.bo.knowledge.entity.KnowledgeDocument;

import java.time.Instant;

public record DocumentResponse(Long id, String title, String fileName, String format, int version,
                               int chunkCount, int removedLines, Instant ingestedAt, boolean duplicate) {

    public static DocumentResponse from(KnowledgeDocument d, boolean duplicate) {
        return new DocumentResponse(d.getId(), d.getTitle(), d.getFileName(), d.getFormat(), d.getVersion(),
                d.getChunkCount(), d.getRemovedLines(), d.getIngestedAt(), duplicate);
    }
}
