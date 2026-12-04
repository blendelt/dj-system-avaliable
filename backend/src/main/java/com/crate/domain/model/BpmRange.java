package com.crate.domain.model;

import com.crate.domain.exception.InvalidBriefException;

/** Faixa de BPM aceita para o set. */
public record BpmRange(int min, int max) {

    public static final int LOWEST = 60;
    public static final int HIGHEST = 200;

    public BpmRange {
        if (min < LOWEST || max > HIGHEST) {
            throw new InvalidBriefException("BPM precisa ficar entre %d e %d".formatted(LOWEST, HIGHEST));
        }
        if (min > max) {
            throw new InvalidBriefException("BPM mínimo maior que o máximo");
        }
    }

    public boolean contains(int bpm) {
        return bpm >= min && bpm <= max;
    }
}
