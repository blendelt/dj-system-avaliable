package com.crate.domain.service;

import com.crate.domain.model.Brief;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.Slot;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

/** Divide o set em slots e calcula a energia-alvo (e a cor, se houver jornada) de cada um. */
public final class SlotPlanner {

    public static final int MINUTES_PER_TRACK = 6;
    public static final int MIN_TRACKS = 4;
    public static final int MAX_TRACKS = 24;

    /** Quantas faixas cabem no set (uma a cada ~6 minutos, entre 4 e 24). */
    public int trackCountFor(Duration setLength) {
        long count = Math.round(setLength.toMinutes() / (double) MINUTES_PER_TRACK);
        return (int) Math.max(MIN_TRACKS, Math.min(MAX_TRACKS, count));
    }

    public List<Slot> plan(Brief brief) {
        return plan(brief.curve(), brief.setLength(), trackCountFor(brief.setLength()), brief.colorJourney());
    }

    /** Planeja exatamente {@code count} slots (útil quando a lista de faixas já existe). */
    public List<Slot> plan(EnergyCurve curve, Duration setLength, int count) {
        return plan(curve, setLength, count, ColorJourney.FREE);
    }

    /** Como {@link #plan(EnergyCurve, Duration, int)}, com a cor de cada trecho vinda da jornada. */
    public List<Slot> plan(EnergyCurve curve, Duration setLength, int count, ColorJourney colors) {
        if (count < 1) {
            return List.of();
        }
        long secondsPerSlot = setLength.toSeconds() / count;
        return IntStream.range(0, count)
                .mapToObj(i -> new Slot(
                        i + 1,
                        Duration.ofSeconds(secondsPerSlot * i),
                        curve.energyAt((i + 0.5) / count),
                        colors.colorFor(i + 1, count)))
                .toList();
    }
}
