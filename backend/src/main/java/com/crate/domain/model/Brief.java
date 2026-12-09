package com.crate.domain.model;

import com.crate.domain.exception.InvalidBriefException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/** O pedido do DJ: sensação, vertentes, referências, tempo, mix de popularidade, curva de energia e jornada de cores. */
public record Brief(
        String mood,
        List<String> genres,
        List<String> referenceArtists,
        List<String> referenceTracks,
        Duration setLength,
        BpmRange bpmRange,
        PopularityMix popularity,
        EnergyCurve curve,
        ColorJourney colorJourney) {

    public static final int MAX_MOOD_LENGTH = 10_000;
    public static final int MAX_LIST_SIZE = 20;
    public static final Duration MIN_SET = Duration.ofMinutes(15);
    public static final Duration MAX_SET = Duration.ofMinutes(360);

    public Brief {
        mood = mood == null ? "" : mood.strip();
        if (mood.length() > MAX_MOOD_LENGTH) {
            throw new InvalidBriefException("Descrição longa demais (máx. %d caracteres)".formatted(MAX_MOOD_LENGTH));
        }
        genres = cleanList(genres, "vertentes");
        referenceArtists = cleanList(referenceArtists, "artistas de referência");
        referenceTracks = cleanList(referenceTracks, "faixas de referência");
        Objects.requireNonNull(setLength, "setLength");
        if (setLength.compareTo(MIN_SET) < 0 || setLength.compareTo(MAX_SET) > 0) {
            throw new InvalidBriefException("O set precisa ter entre 15 e 360 minutos");
        }
        Objects.requireNonNull(bpmRange, "bpmRange");
        popularity = popularity == null ? PopularityMix.BALANCED : popularity;
        Objects.requireNonNull(curve, "curve");
        colorJourney = colorJourney == null ? ColorJourney.FREE : colorJourney;
    }

    /** Briefing sem jornada de cores (cores livres). */
    public Brief(String mood, List<String> genres, List<String> referenceArtists, List<String> referenceTracks,
                 Duration setLength, BpmRange bpmRange, PopularityMix popularity, EnergyCurve curve) {
        this(mood, genres, referenceArtists, referenceTracks, setLength, bpmRange, popularity, curve, ColorJourney.FREE);
    }

    private static List<String> cleanList(List<String> values, String label) {
        if (values == null) {
            return List.of();
        }
        var cleaned = values.stream().filter(Objects::nonNull).map(String::strip).filter(s -> !s.isEmpty()).distinct().toList();
        if (cleaned.size() > MAX_LIST_SIZE) {
            throw new InvalidBriefException("No máximo %d %s".formatted(MAX_LIST_SIZE, label));
        }
        return cleaned;
    }
}
