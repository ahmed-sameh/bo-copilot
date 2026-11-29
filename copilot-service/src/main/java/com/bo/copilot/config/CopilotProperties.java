package com.bo.copilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Values from the "copilot:" block in application.yml. */
@ConfigurationProperties(prefix = "copilot")
public record CopilotProperties(
        int topK,
        double minSimilarity,
        int maxIterations,
        int stepTimeoutSeconds,
        double promptPricePer1k,
        double completionPricePer1k) {
}
