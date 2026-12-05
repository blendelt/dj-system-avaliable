package com.crate.adapter.out.claude;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuração da integração com o Claude ({@code crate.claude.*}). */
@ConfigurationProperties("crate.claude")
public record ClaudeProperties(
        Engine engine,
        String apiKey,
        String model,
        String effort,
        int maxSearches,
        int maxPageFetches,
        int maxContinuations,
        long maxTokens,
        String cliCommand,
        Duration cliTimeout) {

    /**
     * Como falar com o Claude. {@code API}: chave da API. {@code CLI}: Claude Code logado nesta máquina.
     * {@code AUTO} (padrão): chave se houver; senão, no modo local, o Claude Code da máquina.
     */
    public enum Engine { AUTO, API, CLI }

    public ClaudeProperties {
        engine = engine == null ? Engine.AUTO : engine;
        model = model == null || model.isBlank() ? "claude-opus-5-5" : model;
        effort = effort == null || effort.isBlank() ? "medium" : effort;
        maxSearches = maxSearches <= 0 ? 10 : maxSearches;
        maxPageFetches = maxPageFetches <= 0 ? 4 : maxPageFetches;
        maxContinuations = maxContinuations <= 0 ? 4 : maxContinuations;
        maxTokens = maxTokens <= 0 ? 32_000 : maxTokens;
        cliCommand = cliCommand == null || cliCommand.isBlank() ? "claude" : cliCommand;
        cliTimeout = cliTimeout == null || cliTimeout.isNegative() || cliTimeout.isZero() ? Duration.ofMinutes(10) : cliTimeout;
    }

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
