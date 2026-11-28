package com.bo.knowledge.ingestion;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * STAGE 1 - EXTRACT.
 * PDF: one section per page (so we can cite "page 3").
 * Markdown: one section per heading (so we can cite "section: Replacement fees").
 */
@Component
public class TextExtractor {

    public List<ExtractedSection> extract(String fileName, byte[] bytes) throws IOException {
        String name = fileName.toLowerCase();
        if (name.endsWith(".pdf")) {
            return extractPdf(bytes);
        }
        if (name.endsWith(".md") || name.endsWith(".markdown")) {
            return extractMarkdown(new String(bytes, StandardCharsets.UTF_8));
        }
        throw new IllegalArgumentException("Only .pdf and .md files are supported");
    }

    private List<ExtractedSection> extractPdf(byte[] bytes) throws IOException {
        List<ExtractedSection> pages = new ArrayList<>();
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(new ExtractedSection("Page " + page, page, stripper.getText(pdf)));
            }
        }
        return pages;
    }

    private List<ExtractedSection> extractMarkdown(String markdown) {
        List<ExtractedSection> sections = new ArrayList<>();
        String currentHeading = "Introduction";
        StringBuilder text = new StringBuilder();

        for (String line : markdown.split("\n")) {
            if (line.startsWith("#")) {                       // a new heading starts a new section
                if (!text.isEmpty()) {
                    sections.add(new ExtractedSection(currentHeading, null, text.toString()));
                }
                currentHeading = line.replace("#", "").trim();
                text = new StringBuilder();
            } else {
                text.append(line).append('\n');
            }
        }
        if (!text.isEmpty()) {
            sections.add(new ExtractedSection(currentHeading, null, text.toString()));
        }
        return sections;
    }
}
