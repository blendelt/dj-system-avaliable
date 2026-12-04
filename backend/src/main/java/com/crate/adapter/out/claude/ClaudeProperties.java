package com.crate.adapter.out.claude;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuração da integração com o Claude ({@code crate.claude.*}). */
@ConfigurationProperties("crate.claude")
public record ClaudeProperties(
        String apiKey,
        String model,
        String effort,
        int maxSearches,
        int maxPageFetches,
        int maxContinuations,
        long maxTokens) {

    public ClaudeProperties {
        model = model == null || model.isBlank() ? "claude-opus-5-5" : model;
        effort = effort == null || effort.isBlank() ? "medium" : effort;
        maxSearches = maxSearches <= 0 ? 10 : maxSearches;
        maxPageFetches = maxPageFetches <= 0 ? 4 : maxPageFetches;
        maxContinuations = maxContinuations <= 0 ? 4 : maxContinuations;
        maxTokens = maxTokens <= 0 ? 32_000 : maxTokens;
    }

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
