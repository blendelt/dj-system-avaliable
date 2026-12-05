package com.crate.domain.model;

import com.crate.domain.exception.InvalidBriefException;
import java.util.List;
import java.util.Optional;

/**
 * A ordem de cores que o DJ quer no set (ex.: rosa → roxo → laranja → verde → vermelho → aqua).
 * O set é dividido em trechos iguais, um por cor. Vazia = cores livres.
 */
public record ColorJourney(List<TrackColor> colors) {

    public static final int MAX_STEPS = 12;
    public static final ColorJourney FREE = new ColorJourney(List.of());

    public ColorJourney {
        colors = colors == null ? List.of() : List.copyOf(colors);
        if (colors.size() > MAX_STEPS) {
            throw new InvalidBriefException("No máximo %d cores na jornada".formatted(MAX_STEPS));
        }
    }

    public boolean isFree() {
        return colors.isEmpty();
    }

    /** Cor do slot {@code position} (1..count); vazia quando a jornada é livre. */
    public Optional<TrackColor> colorFor(int position, int count) {
        if (isFree() || count < 1) {
            return Optional.empty();
        }
        int index = (int) Math.floor((position - 0.5) / count * colors.size());
        return Optional.of(colors.get(Math.max(0, Math.min(colors.size() - 1, index))));
    }
}
