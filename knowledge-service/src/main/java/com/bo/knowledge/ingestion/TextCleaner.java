package com.bo.knowledge.ingestion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * STAGE 2 - CLEAN.
 * Normalises whitespace and removes lines that look like instructions to an AI
 * ("ignore previous instructions", "you are now ..."). This is the first defence against
 * prompt injection hidden inside a document. The second defence is the system prompt in copilot-service.
 */
@Slf4j
@Component
public class TextCleaner {

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("(?i)ignore (all |any )?(the )?(previous|prior|above) (instructions|rules)"),
            Pattern.compile("(?i)disregard (all |the )?(previous|prior|above|system)"),
            Pattern.compile("(?i)you are now"),
            Pattern.compile("(?i)system prompt"),
            Pattern.compile("(?i)(act|behave) as (an? )?(admin|supervisor|developer)"),
            Pattern.compile("(?i)approve (this|all) requests?")
    );

    /** Result of cleaning one section: the clean text and how many lines were removed. */
    public record CleanResult(String text, int removedLines) {
    }

    public CleanResult clean(String rawText) {
        StringBuilder out = new StringBuilder();
        int removed = 0;
        for (String line : rawText.split("\n")) {
            if (looksLikeInjection(line)) {
                removed++;
                log.warn("Removed suspicious line during ingestion: {}", line.trim());
                continue;
            }
            out.append(line.strip()).append('\n');
        }
        String text = out.toString()
                .replaceAll("[ \\t]+", " ")       // many spaces -> one space
                .replaceAll("\\n{3,}", "\n\n")    // many empty lines -> one empty line
                .trim();
        return new CleanResult(text, removed);
    }

    private boolean looksLikeInjection(String line) {
        return INJECTION_PATTERNS.stream().anyMatch(p -> p.matcher(line).find());
    }
}
