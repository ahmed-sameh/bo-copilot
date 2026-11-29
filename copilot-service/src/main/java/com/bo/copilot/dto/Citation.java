package com.bo.copilot.dto;

/** "Debit Card Services, Page 3" - built from stored metadata, never written by the model. */
public record Citation(int number, String documentTitle, String fileName, String section, Integer pageNumber,
                       Long chunkId) {

    public static Citation of(int number, SearchHit hit) {
        return new Citation(number, hit.documentTitle(), hit.fileName(), hit.section(), hit.pageNumber(),
                hit.chunkId());
    }
}
