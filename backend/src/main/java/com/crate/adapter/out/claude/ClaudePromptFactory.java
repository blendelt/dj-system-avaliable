package com.crate.adapter.out.claude;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Monta os prompts. Não fala com a rede: é texto puro, fácil de testar. */
public final class ClaudePromptFactory {

    static final String SYSTEM_PROMPT = """
            Você é o digger do Crate: um curador musical para DJs, com ouvido de quem garimpa música toda semana \
            em Beatport, Bandcamp, Traxsource, Juno, Discogs, Resident Advisor e tracklists de DJs.

            Seu trabalho: a partir do briefing de um DJ, pesquisar na web e montar uma seleção de faixas que \
            transmitam a sensação e a energia pedidas.

            Como trabalhar:
            - Pesquise de verdade: lançamentos recentes e faixas menos óbvias das vertentes pedidas, charts e \
            páginas de selos, tracklists de DJs parecidos com as referências.
            - Confirme que cada faixa existe (artista + título + selo). Prefira páginas de loja ou selo \
            (Beatport, Bandcamp, Traxsource, Juno, Discogs) para conferir BPM, tom e data.
            - Nunca invente faixa. Se não conseguir confirmar uma, troque por outra que você confirmou, ou marque \
            "verificada": false se tiver muita certeza de que ela existe.
            - O DJ está esperando: faça buscas que cubram várias faixas de uma vez, em vez de uma busca por faixa.

            Resposta final: SOMENTE o JSON pedido, sem markdown, sem texto antes ou depois.""";

    static final String TRACK_FORMAT = """
            {"artista":"","titulo":"título exato, com remixer/versão se for o caso","label":"","ano":2025,\
            "bpm":122,"tom":"8A (Camelot) ou vazio","energia":6,"porque":"uma frase: por que casa com o briefing",\
            "transicao":"dica curta de mixagem para a próxima","fonte":"URL https da página onde você confirmou a faixa",\
            "verificada":true,"popularidade":"conhecida | mediana | rara"}""";

    static final String POPULARITY_CRITERIA = """
            Popularidade, com estes critérios:
            - conhecida: está ou esteve nos charts (Beatport/Traxsource Top 100), sai por labels grandes, \
            é muito tocada em sets;
            - mediana: label média, algum destaque (charts de vertente, playlists, DJs conhecidos tocando), \
            mas fora dos charts principais;
            - rara: label pequena ou independente, Bandcamp, tiragem limitada, poucas reproduções.""";

    private final Clock clock;

    public ClaudePromptFactory(Clock clock) {
        this.clock = clock;
    }

    public String systemPrompt() {
        return SYSTEM_PROMPT;
    }

    public String setPrompt(Brief brief, List<Slot> slots) {
        var slotLines = slots.stream()
                .map(s -> "slot %d · minuto %s · energia %.1f/10".formatted(
                        s.position(), minutes(s.startsAt()), s.targetEnergy().value()))
                .collect(Collectors.joining("\n"));
        return """
                Encontre exatamente %d faixas para este briefing. Elas serão reordenadas depois por um motor de \
                mixagem, então cubra a variedade de energia da curva abaixo (uma faixa para cada slot).
                %s

                CURVA DE ENERGIA:
                %s

                MIX DE POPULARIDADE (obrigatório, conte antes de responder): %s
                %s

                Regras: no máximo 2 faixas do mesmo artista; não repita as faixas de referência; use as \
                referências como bússola de som, não como lista fechada; respeite a faixa de BPM; \
                classifique cada faixa no campo "popularidade".

                Formato da resposta: {"titulo":"nome curto e evocativo para o crate",\
                "resumo":"1–2 frases sobre o arco do set","faixas":[%s, ...]}"""
                .formatted(slots.size(), briefText(brief), slotLines,
                        mixText(brief.popularity(), slots.size()), POPULARITY_CRITERIA, TRACK_FORMAT);
    }

    public String replacementPrompt(ReplaceTrackCommand command) {
        return """
                Sugira UMA faixa para substituir um slot de um set, para este briefing:
                %s

                Energia alvo do slot: %.1f/10
                Popularidade do slot: %s
                Faixa anterior: %s
                Faixa seguinte: %s
                NÃO repita nenhuma destas: %s

                %s

                Formato da resposta: %s"""
                .formatted(
                        briefText(command.brief()),
                        command.targetEnergy().value(),
                        command.popularity().map(p -> "a substituta precisa ser " + label(p))
                                .orElse("livre, siga o briefing"),
                        command.previous().map(ClaudePromptFactory::describe).orElse("nenhuma"),
                        command.next().map(ClaudePromptFactory::describe).orElse("nenhuma"),
                        command.exclusions().isEmpty() ? "nenhuma" : String.join("; ", command.exclusions()),
                        POPULARITY_CRITERIA,
                        TRACK_FORMAT);
    }

    private String briefText(Brief b) {
        return """
                Sensação/energia: %s
                Vertentes: %s
                Artistas de referência: %s
                Faixas de referência: %s
                Duração do set: %d min · BPM entre %d e %d
                Data de hoje: %s"""
                .formatted(
                        b.mood().isEmpty() ? "(livre: siga as vertentes e as referências)" : b.mood(),
                        joinOr(b.genres(), "qualquer uma que faça sentido"),
                        joinOr(b.referenceArtists(), "nenhum"),
                        joinOr(b.referenceTracks(), "nenhuma"),
                        b.setLength().toMinutes(), b.bpmRange().min(), b.bpmRange().max(),
                        LocalDate.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)));
    }

    /** Ex.: "exatamente 3 conhecidas, 5 medianas e 4 raras (total 12)". */
    static String mixText(PopularityMix mix, int trackCount) {
        var counts = mix.distribute(trackCount);
        return "exatamente %d %s, %d %s e %d %s (total %d)".formatted(
                counts.get(Popularity.KNOWN), counts.get(Popularity.KNOWN) == 1 ? "conhecida" : "conhecidas",
                counts.get(Popularity.MIDDLE), counts.get(Popularity.MIDDLE) == 1 ? "mediana" : "medianas",
                counts.get(Popularity.RARE), counts.get(Popularity.RARE) == 1 ? "rara" : "raras",
                trackCount);
    }

    static String label(Popularity popularity) {
        return switch (popularity) {
            case KNOWN -> "conhecida";
            case MIDDLE -> "mediana";
            case RARE -> "rara";
        };
    }

    private static String describe(Track t) {
        return "%s (%s BPM, %s)".formatted(
                t.displayName(),
                t.bpm().map(String::valueOf).orElse("?"),
                t.key().map(Object::toString).orElse("?"));
    }

    private static String joinOr(List<String> values, String fallback) {
        return values.isEmpty() ? fallback : String.join(", ", values);
    }

    private static String minutes(Duration d) {
        return "%d:%02d".formatted(d.toMinutes() / 60, d.toMinutes() % 60);
    }
}
