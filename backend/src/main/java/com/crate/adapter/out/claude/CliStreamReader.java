package com.crate.adapter.out.claude;

import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.DiscoveryFailedException.Reason;
import com.crate.application.progress.ProgressEvent;
import com.crate.application.progress.ProgressListener;
import java.net.URI;
import java.util.Locale;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Lê, linha a linha, a saída {@code stream-json} do Claude Code ({@code claude -p}):
 * traduz as ferramentas usadas em eventos de progresso e junta o texto final.
 */
final class CliStreamReader {

    private final ProgressListener listener;
    private final ObjectMapper mapper;
    private final StringBuilder text = new StringBuilder();
    private boolean composing;
    private JsonNode result;

    CliStreamReader(ProgressListener listener, ObjectMapper mapper) {
        this.listener = listener;
        this.mapper = mapper;
    }

    void accept(String line) {
        if (line == null || line.isBlank()) {
            return;
        }
        JsonNode event;
        try {
            event = mapper.readTree(line);
        } catch (JacksonException e) {
            return; // linha que não é JSON (aviso do CLI): ignora
        }
        switch (event.path("type").asString("")) {
            case "assistant" -> event.path("message").path("content").forEach(this::assistantBlock);
            case "user" -> event.path("message").path("content").forEach(this::toolResult);
            case "result" -> result = event;
            default -> { }
        }
    }

    /** O texto escrito pelo modelo; falha se o Claude Code terminou com erro ou sem resultado. */
    boolean finished() {
        return result != null;
    }

    String text() {
        if (result == null) {
            throw new DiscoveryFailedException(Reason.UNAVAILABLE, "O Claude Code terminou sem resultado");
        }
        if (result.path("is_error").asBoolean(false) || !"success".equals(result.path("subtype").asString(""))) {
            throw failure(result.path("result").asString(result.path("subtype").asString("")));
        }
        if (text.isEmpty()) {
            return result.path("result").asString("");
        }
        return text.toString();
    }

    private void assistantBlock(JsonNode block) {
        switch (block.path("type").asString("")) {
            case "tool_use" -> {
                var input = block.path("input");
                switch (block.path("name").asString("")) {
                    case "WebSearch" -> listener.on(new ProgressEvent.Searching(input.path("query").asString("")));
                    case "WebFetch" -> listener.on(new ProgressEvent.ReadingPage(host(input.path("url").asString(""))));
                    default -> listener.on(new ProgressEvent.Filtering());
                }
            }
            case "text" -> {
                var chunk = block.path("text").asString("");
                if (!chunk.isBlank()) {
                    if (!composing) {
                        composing = true;
                        listener.on(new ProgressEvent.Composing());
                    }
                    text.append(chunk);
                }
            }
            default -> { }
        }
    }

    /** Resultado de busca vem como texto com "Links: [...]"; conta os links para o progresso. */
    private void toolResult(JsonNode block) {
        if (!"tool_result".equals(block.path("type").asString(""))) {
            return;
        }
        var content = block.path("content");
        var body = new StringBuilder(content.asString(""));
        content.forEach(part -> body.append(part.path("text").asString("")));
        int start = body.indexOf("Links: [");
        if (start < 0) {
            return;
        }
        int end = body.indexOf("\n", start);
        var json = body.substring(start + "Links: ".length(), end < 0 ? body.length() : end);
        try {
            var links = mapper.readTree(json);
            if (links.isArray() && !links.isEmpty()) {
                listener.on(new ProgressEvent.ResultsFound(links.size()));
            }
        } catch (JacksonException e) {
            // formato diferente: só não mostra a contagem
        }
    }

    static DiscoveryFailedException failure(String detail) {
        var lower = detail.toLowerCase(Locale.ROOT);
        if (lower.contains("login") || lower.contains("log in") || lower.contains("authenticat") || lower.contains("oauth")) {
            return new DiscoveryFailedException(Reason.NOT_CONFIGURED, "Claude Code sem login: " + detail);
        }
        if (lower.contains("limit") || lower.contains("rate") || lower.contains("quota")) {
            return new DiscoveryFailedException(Reason.RATE_LIMITED, "Limite de uso do Claude: " + detail);
        }
        return new DiscoveryFailedException(Reason.UNAVAILABLE, "O Claude Code falhou: " + detail);
    }

    private static String host(String url) {
        try {
            var host = URI.create(url).getHost();
            return host == null ? "" : host.replaceFirst("^www\\.", "");
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
