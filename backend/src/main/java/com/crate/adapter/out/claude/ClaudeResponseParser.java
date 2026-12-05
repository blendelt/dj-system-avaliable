package com.crate.adapter.out.claude;

import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.domain.exception.InvalidTrackException;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.DiscoveredSet;
import com.crate.domain.model.Energy;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.Track;
import java.net.URI;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Converte o texto final do Claude em objetos de domínio.
 * É tolerante: um campo ruim vira "ausente" em vez de derrubar o crate inteiro.
 */
public final class ClaudeResponseParser {

    private static final int MAX_JSON_ATTEMPTS = 200;

    private final ObjectMapper mapper;

    public ClaudeResponseParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public DiscoveredSet parseSet(String text) {
        var root = extractJson(text);
        var tracks = new ArrayList<Track>();
        for (JsonNode node : root.path("faixas")) {
            toTrack(node).ifPresent(tracks::add);
        }
        if (tracks.isEmpty()) {
            throw invalid("Nenhuma faixa válida veio na resposta");
        }
        return new DiscoveredSet(string(root, "titulo"), string(root, "resumo"), tracks);
    }

    public Track parseTrack(String text) {
        var root = extractJson(text);
        var node = root.has("faixas") ? root.path("faixas").path(0) : root;
        return toTrack(node).orElseThrow(() -> invalid("A faixa substituta veio sem artista ou título"));
    }

    /** Acha o primeiro objeto JSON válido no texto (o modelo às vezes escreve algo antes). */
    JsonNode extractJson(String text) {
        var cleaned = text == null ? "" : text.replaceAll("```(?:json)?", "");
        int end = cleaned.lastIndexOf('}');
        int start = cleaned.indexOf('{');
        for (int attempts = 0; start >= 0 && start < end && attempts < MAX_JSON_ATTEMPTS; attempts++) {
            try {
                var node = mapper.readTree(cleaned.substring(start, end + 1));
                if (node.isObject()) {
                    return node;
                }
            } catch (JacksonException ignored) {
                // tenta a próxima chave de abertura
            }
            start = cleaned.indexOf('{', start + 1);
        }
        throw invalid("O Claude não devolveu o crate no formato esperado");
    }

    private Optional<Track> toTrack(JsonNode n) {
        try {
            return Optional.of(Track.builder(string(n, "artista"), string(n, "titulo"))
                    .label(string(n, "label"))
                    .releaseYear(intIn(n, "ano", 1950, 2100))
                    .bpm(intIn(n, "bpm", 40, 250))
                    .key(CamelotKey.parse(string(n, "tom")).orElse(null))
                    .energy(n.path("energia").isNumber() ? Energy.clamped(n.path("energia").asDouble()) : null)
                    .rationale(string(n, "porque"))
                    .transitionTip(string(n, "transicao"))
                    .source(httpsUri(string(n, "fonte")))
                    .verified(n.path("verificada").asBoolean(false))
                    .popularity(popularity(string(n, "popularidade")))
                    .build());
        } catch (InvalidTrackException e) {
            return Optional.empty();
        }
    }

    /** Aceita "conhecida", "Mediana", "rara" (e os equivalentes em inglês); o resto vira ausente. */
    static Popularity popularity(String value) {
        var normalized = value.toLowerCase(Locale.ROOT).strip();
        if (normalized.startsWith("conhecid") || normalized.startsWith("known") || normalized.startsWith("popular")) {
            return Popularity.KNOWN;
        }
        if (normalized.startsWith("median") || normalized.startsWith("middle") || normalized.startsWith("mid")) {
            return Popularity.MIDDLE;
        }
        if (normalized.startsWith("rar") || normalized.startsWith("underground")) {
            return Popularity.RARE;
        }
        return null;
    }

    private static String string(JsonNode n, String field) {
        var value = n.path(field);
        return value.isValueNode() ? value.asString("").strip() : "";
    }

    private static Integer intIn(JsonNode n, String field, int min, int max) {
        var value = n.path(field);
        if (!value.isNumber()) {
            return null;
        }
        int v = (int) Math.round(value.asDouble());
        return v >= min && v <= max ? v : null;
    }

    private static URI httpsUri(String raw) {
        if (raw == null || !raw.regionMatches(true, 0, "https://", 0, 8)) {
            return null;
        }
        try {
            return URI.create(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static DiscoveryFailedException invalid(String message) {
        return new DiscoveryFailedException(DiscoveryFailedException.Reason.INVALID_RESPONSE, message);
    }
}
