package com.bo.knowledge.dto;

import java.util.List;

/** bestSemanticScore = highest cosine similarity among the hits (0 when nothing was found). */
public record SearchResponse(String query, List<SearchHit> hits, double bestSemanticScore) {
}
