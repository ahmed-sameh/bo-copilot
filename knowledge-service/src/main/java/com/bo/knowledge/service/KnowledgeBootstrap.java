package com.bo.knowledge.service;

import com.bo.knowledge.config.KnowledgeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * On startup, ingests every .pdf/.md file in knowledge.bootstrap-folder.
 * Safe to run on every start: files already ingested are skipped by their hash.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeBootstrap implements ApplicationRunner {

    private final KnowledgeProperties properties;
    private final IngestionService ingestionService;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        String folder = properties.bootstrapFolder();
        if (folder == null || folder.isBlank() || !Files.isDirectory(Path.of(folder))) {
            log.info("No knowledge bootstrap folder configured, skipping");
            return;
        }
        List<Path> files;
        try (Stream<Path> stream = Files.list(Path.of(folder))) {
            files = stream.filter(p -> p.toString().matches("(?i).*\\.(pdf|md)$")).sorted().toList();
        }
        for (Path file : files) {
            try {
                ingestionService.ingest(file.getFileName().toString(), null, Files.readAllBytes(file));
            } catch (Exception e) {
                log.error("Could not ingest {}: {}", file, e.getMessage());
            }
        }
    }
}
