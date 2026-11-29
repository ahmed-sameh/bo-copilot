package com.bo.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(
        @NotBlank @Size(max = 1000) String query,
        @Min(1) @Max(20) Integer topK) {

    public int topKOrDefault() {
        return topK == null ? 5 : topK;
    }
}
