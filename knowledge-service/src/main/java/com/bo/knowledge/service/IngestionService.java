package com.bo.knowledge.service;

import com.bo.knowledge.entity.KnowledgeDocument;
import com.bo.knowledge.ingestion.*;
import com.bo.knowledge.repository.ChunkRepository;
import com.bo.knowledge.repository.DocumentRepository;
import com.bo.knowledge.dto.DocumentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * Runs the ingestion pipeline: duplicate check -> extract -> clean -> chunk -> embed -> index.
 * Each stage is its own class so you can show (and unit test) them one by one.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private final TextExtractor extractor;
    private final TextCleaner cleaner;
    private final TextChunker chunker;
    private final EmbeddingStage embedder;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;

    /** All ingested documents. */
    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocuments() {
        return documentRepository.findAll().stream()
                .map(d -> DocumentResponse.from(d, false))
                .toList();
    }

    @Transactional
    public DocumentResponse ingest(String fileName, String title, byte[] bytes) throws IOException {
        // 0. same bytes already ingested? -> do nothing
        String hash = sha256(bytes);
        Optional<KnowledgeDocument> existing = documentRepository.findByContentHash(hash);
        if (existing.isPresent()) {
            log.info("Skipped duplicate document {}", fileName);
            return DocumentResponse.from(existing.get(), true);
        }

        // 1. extract
        List<ExtractedSection> raw = extractor.extract(fileName, bytes);

        // 2. clean
        List<ExtractedSection> clean = new ArrayList<>();
        int removedLines = 0;
        for (ExtractedSection s : raw) {
            TextCleaner.CleanResult result = cleaner.clean(s.text());
            removedLines += result.removedLines();
            if (!result.text().isBlank()) {
                clean.add(new ExtractedSection(s.section(), s.pageNumber(), result.text()));
            }
        }

        // 3. chunk
        List<Chunk> chunks = chunker.chunk(clean);
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("No text found in " + fileName);
        }

        // 4. embed (the slowest stage: one call to Ollama for all chunks)
        log.info("Embedding {} chunks of {} ...", chunks.size(), fileName);
        List<float[]> embeddings = embedder.embedAll(chunks);

        // 5. index (a new file with an existing title = a new version of that document)
        String docTitle = (title == null || title.isBlank()) ? fileName : title;
        KnowledgeDocument document = documentRepository.save(KnowledgeDocument.builder()
                .title(docTitle)
                .fileName(fileName)
                .format(fileName.toLowerCase().endsWith(".pdf") ? "PDF" : "MARKDOWN")
                .contentHash(hash)
                .version((int) documentRepository.countByTitle(docTitle) + 1)
                .chunkCount(chunks.size())
                .removedLines(removedLines)
                .ingestedAt(Instant.now())
                .build());
        chunkRepository.saveAll(document.getId(), chunks, embeddings);

        log.info("Ingested {}: {} sections, {} chunks, {} suspicious lines removed",
                fileName, clean.size(), chunks.size(), removedLines);
        return DocumentResponse.from(document, false);
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
