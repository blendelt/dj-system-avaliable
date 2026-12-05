package com.crate.domain.model;

import java.time.Duration;
import java.util.Optional;

/** Um espaço do set: posição (1..n), quando começa, a energia esperada e, se o DJ pediu, a cor do trecho. */
public record Slot(int position, Duration startsAt, Energy targetEnergy, Optional<TrackColor> targetColor) {
    public Slot {
        if (position < 1) {
            throw new IllegalArgumentException("Posição começa em 1");
        }
        targetColor = targetColor == null ? Optional.empty() : targetColor;
    }

    public Slot(int position, Duration startsAt, Energy targetEnergy) {
        this(position, startsAt, targetEnergy, Optional.empty());
    }

    /** Estrelas que combinam com a energia do slot. */
    public Stars targetStars() {
        return Stars.forEnergy(targetEnergy);
    }
}
