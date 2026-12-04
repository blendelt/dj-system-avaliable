package com.crate.domain.model;

/** Avaliação da passagem entre duas posições vizinhas do set (custos de 0 a 1). */
public record TransitionReport(
        int fromPosition,
        int toPosition,
        double harmonicCost,
        double bpmCost,
        double energyCost,
        TransitionQuality quality) {
}
