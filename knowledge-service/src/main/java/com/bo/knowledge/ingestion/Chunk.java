package com.bo.knowledge.ingestion;

/** A small piece of a section, ready to be embedded and stored. */
public record Chunk(int index, String section, Integer pageNumber, String content) {
}
