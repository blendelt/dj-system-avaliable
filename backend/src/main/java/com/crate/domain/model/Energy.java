package com.crate.domain.model;

/** Nível de energia na pista, de 0 (ambient) a 10 (pico). */
public record Energy(double value) {

    public static final double MIN = 0;
    public static final double MAX = 10;

    public Energy {
        if (Double.isNaN(value) || value < MIN || value > MAX) {
            throw new IllegalArgumentException("Energia precisa estar entre 0 e 10");
        }
    }

    public static Energy clamped(double value) {
        return new Energy(Math.max(MIN, Math.min(MAX, value)));
    }
}
