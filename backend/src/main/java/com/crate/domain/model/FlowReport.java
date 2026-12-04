package com.crate.domain.model;

import java.util.List;

/**
 * Nota de fluidez do set (0–100) e o detalhe de cada transição.
 * Use {@link #unavailable()} quando o motor de set não pôde calcular (objeto nulo).
 */
public record FlowReport(int score, List<TransitionReport> transitions, boolean available) {

    private static final FlowReport UNAVAILABLE = new FlowReport(0, List.of(), false);

    public FlowReport {
        if (available && (score < 0 || score > 100)) {
            throw new IllegalArgumentException("Nota de fluidez fora de 0–100");
        }
        transitions = List.copyOf(transitions);
    }

    public static FlowReport of(int score, List<TransitionReport> transitions) {
        return new FlowReport(score, transitions, true);
    }

    public static FlowReport unavailable() {
        return UNAVAILABLE;
    }
}
