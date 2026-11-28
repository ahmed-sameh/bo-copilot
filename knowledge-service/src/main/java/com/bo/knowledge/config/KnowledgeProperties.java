package com.bo.knowledge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Values from the "knowledge:" block in application.yml. */
@ConfigurationProperties(prefix = "knowledge")
public record KnowledgeProperties(int chunkSize, int chunkOverlap, String bootstrapFolder) {
}
