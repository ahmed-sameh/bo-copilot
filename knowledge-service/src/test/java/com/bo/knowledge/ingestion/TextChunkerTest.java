package com.bo.knowledge.ingestion;

import com.bo.knowledge.config.KnowledgeProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker(new KnowledgeProperties(100, 20, null));

    @Test
    void shortSectionGivesOneChunkWithItsCitation() {
        List<Chunk> chunks = chunker.chunk(List.of(new ExtractedSection("Page 2", 2, "A short paragraph about debit card fees.")));
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).pageNumber()).isEqualTo(2);
        assertThat(chunks.get(0).section()).isEqualTo("Page 2");
    }

    @Test
    void longSectionIsSplitWithoutLosingWords() {
        String text = "word ".repeat(30) + "MIDDLE " + "word ".repeat(30) + "END";
        List<Chunk> chunks = chunker.chunk(List.of(new ExtractedSection("Fees", null, text)));
        assertThat(chunks.size()).isGreaterThan(2);
        assertThat(chunks).allMatch(c -> c.content().length() <= 100);
        assertThat(String.join(" ", chunks.stream().map(Chunk::content).toList())).contains("MIDDLE").endsWith("END");
    }
}
