package com.crate.domain.model;

import java.time.Duration;

/** Um espaço do set: posição (1..n), quando começa e a energia esperada ali. */
public record Slot(int position, Duration startsAt, Energy targetEnergy) {
    public Slot {
        if (position < 1) {
            throw new IllegalArgumentException("Posição começa em 1");
        }
    }
}
