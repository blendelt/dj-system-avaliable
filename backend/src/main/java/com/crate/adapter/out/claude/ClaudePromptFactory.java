package com.crate.adapter.out.claude;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.domain.model.Brief;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Stars;
import com.crate.domain.model.Track;
import com.crate.domain.model.TrackColor;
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
            "verificada":true,"popularidade":"conhecida | mediana | rara","estrelas":3,\
            "cor":"roxo | rosa | laranja | vermelho | aqua | verde | azul"}""";

    static final String STARS_AND_COLORS = """
            Estrelas e cores (classifique TODA faixa; vale a sensação de aceleração e groove, o BPM só ajuda):
            Estrelas = energia e momento do set:
            - 1: warmup, lenta ou lenta com groove; abertura;
            - 2: warmup mais movimentado, com diferença perceptível de energia; início para meio;
            - 3: pista, dançante, groove intenso e mais acelerada; meio para meio-final;
            - 4: energia alta, geralmente entre 128 e 140 BPM; meio-final e final.
            Cor = atmosfera (escolha UMA, a que domina):
            - roxo: hipnose, fantasia, espaço e sons elementais;
            - rosa: savana, floresta, África, batuques, animais e safari;
            - laranja: indústria, ferramentas, máquinas, fábricas e automóveis, com groove para crescer a energia;
            - vermelho: pedrada, muito groove, impacto, pista fazendo careta;
            - aqua: emoção, amanhecer, elegância, vitória, esperança, paz e encerramento;
            - verde: super trunfo, vocal ou sample famoso, nostalgia, melodia e groove intenso para cantar junto;
            - azul: trevas, apocalipse, guerra, destruição, doidera, palhaços, tensão e suspense.""";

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
                .map(s -> String.format(Locale.ROOT, "slot %d · minuto %s · energia %.1f/10 · %s%s",
                        s.position(), minutes(s.startsAt()), s.targetEnergy().value(),
                        starsText(s.targetStars()), s.targetColor().map(c -> " · cor " + label(c)).orElse("")))
                .collect(Collectors.joining("\n"));
        var journey = brief.colorJourney().isFree()
                ? "Cores livres: escolha pela sensação do briefing e classifique cada faixa."
                : "JORNADA DE CORES (obrigatória): " + journeyText(brief.colorJourney())
                        + ". Cada slot já diz a cor do seu trecho: a faixa daquele slot precisa ter essa atmosfera.";
        return """
                Encontre exatamente %d faixas para este briefing. Elas serão reordenadas depois por um motor de \
                mixagem, então cubra a variedade de energia da curva abaixo (uma faixa para cada slot).
                %s

                CURVA DE ENERGIA:
                %s

                %s

                MIX DE POPULARIDADE (obrigatório, conte antes de responder): %s
                %s

                %s

                Regras: no máximo 2 faixas do mesmo artista; não repita as faixas de referência; use as \
                referências como bússola de som, não como lista fechada; respeite a faixa de BPM; \
                as estrelas de cada faixa devem seguir as do slot; classifique cada faixa nos campos \
                "popularidade", "estrelas" e "cor".

                Formato da resposta: {"titulo":"nome curto e evocativo para o crate",\
                "resumo":"1–2 frases sobre o arco do set","faixas":[%s, ...]}"""
                .formatted(slots.size(), briefText(brief), slotLines, journey,
                        mixText(brief.popularity(), slots.size()), POPULARITY_CRITERIA, STARS_AND_COLORS, TRACK_FORMAT);
    }

    public String replacementPrompt(ReplaceTrackCommand command) {
        return String.format(Locale.ROOT, """
                Sugira UMA faixa para substituir um slot de um set, para este briefing:
                %s

                Energia alvo do slot: %.1f/10
                Popularidade do slot: %s
                Estrelas do slot: %s
                Cor do slot: %s
                Faixa anterior: %s
                Faixa seguinte: %s
                NÃO repita nenhuma destas: %s

                %s

                %s

                Formato da resposta: %s""",
                briefText(command.brief()),
                command.targetEnergy().value(),
                command.popularity().map(p -> "a substituta precisa ser " + label(p))
                        .orElse("livre, siga o briefing"),
                command.stars().map(st -> starsText(st) + " (a substituta precisa ter as mesmas)")
                        .orElse(starsText(Stars.forEnergy(command.targetEnergy())) + " (pela energia alvo)"),
                command.color().map(c -> label(c) + " (a substituta precisa ter a mesma atmosfera)")
                        .orElse("livre, siga o briefing"),
                command.previous().map(ClaudePromptFactory::describe).orElse("nenhuma"),
                command.next().map(ClaudePromptFactory::describe).orElse("nenhuma"),
                command.exclusions().isEmpty() ? "nenhuma" : String.join("; ", command.exclusions()),
                POPULARITY_CRITERIA,
                STARS_AND_COLORS,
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

    /** Ex.: "rosa → roxo → laranja". */
    static String journeyText(ColorJourney journey) {
        return journey.colors().stream().map(ClaudePromptFactory::label).collect(Collectors.joining(" → "));
    }

    static String starsText(Stars stars) {
        return stars.value() + (stars.value() == 1 ? " estrela" : " estrelas");
    }

    static String label(TrackColor color) {
        return switch (color) {
            case PURPLE -> "roxo";
            case PINK -> "rosa";
            case ORANGE -> "laranja";
            case RED -> "vermelho";
            case AQUA -> "aqua";
            case GREEN -> "verde";
            case BLUE -> "azul";
        };
    }

    private static String describe(Track t) {
        return "%s (%s BPM, %s)".formatted(
                t.displayName(),
                t.bpm().map(String::valueOf).orElse("?"),
                t.key().map(Object::toString).orElse("?"))
                + t.stars().map(st -> ", " + starsText(st)).orElse("")
                + t.color().map(c -> ", " + label(c)).orElse("");
    }

    private static String joinOr(List<String> values, String fallback) {
        return values.isEmpty() ? fallback : String.join(", ", values);
    }

    private static String minutes(Duration d) {
        return "%d:%02d".formatted(d.toMinutes() / 60, d.toMinutes() % 60);
    }
}
