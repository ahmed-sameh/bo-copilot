package com.bo.knowledge.ingestion;

import com.bo.knowledge.config.KnowledgeProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * STAGE 3 - CHUNK.
 * Splits each section into pieces of about chunkSize characters, with chunkOverlap characters
 * repeated between neighbours so a sentence cut in half still appears whole in one chunk.
 * A chunk never crosses a page or section border, so every chunk has exactly one citation.
 */
@Component
@RequiredArgsConstructor
public class TextChunker {

    private final KnowledgeProperties properties;

    public List<Chunk> chunk(List<ExtractedSection> sections) {
        List<Chunk> chunks = new ArrayList<>();
        int index = 0;
        for (ExtractedSection section : sections) {
            for (String piece : split(section.text())) {
                chunks.add(new Chunk(index++, section.section(), section.pageNumber(), piece));
            }
        }
        return chunks;
    }

    private List<String> split(String text) {
        List<String> pieces = new ArrayList<>();
        int size = properties.chunkSize();
        int overlap = properties.chunkOverlap();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + size, text.length());
            // try not to cut a word: move the end back to the last space
            if (end < text.length()) {
                int lastSpace = text.lastIndexOf(' ', end);
                if (lastSpace > start + size / 2) {
                    end = lastSpace;
                }
            }
            String piece = text.substring(start, end).trim();
            if (piece.length() > 30) {          // skip tiny leftovers like a lone page number
                pieces.add(piece);
            }
            if (end == text.length()) {
                break;
            }
            start = end - overlap;              // step back so neighbour chunks share some text
        }
        return pieces;
    }
}
