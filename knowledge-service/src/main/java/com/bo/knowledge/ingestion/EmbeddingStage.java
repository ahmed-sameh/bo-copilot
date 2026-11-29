package com.bo.knowledge.ingestion;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * STAGE 4 - EMBED.
 * Turns text into vectors with the Ollama embedding model (nomic-embed-text, 768 numbers per text).
 * Texts that mean the same thing get vectors that point in the same direction.
 */
@Component
@RequiredArgsConstructor
public class EmbeddingStage {

    private final EmbeddingModel embeddingModel;

    public List<float[]> embedAll(List<Chunk> chunks) {
        List<String> texts = chunks.stream().map(Chunk::content).toList();
        return embeddingModel.embed(texts);
    }

    public float[] embed(String text) {
        return embeddingModel.embed(text);
    }
}
