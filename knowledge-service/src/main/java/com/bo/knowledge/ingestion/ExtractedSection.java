package com.bo.knowledge.ingestion;

/** Raw text of one PDF page or one Markdown section, before cleaning. */
public record ExtractedSection(String section, Integer pageNumber, String text) {
}
