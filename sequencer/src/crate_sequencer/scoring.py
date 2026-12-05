"""Avaliação de fluidez de um set numa ordem dada."""

from __future__ import annotations

from collections.abc import Sequence

from .model import FlowReport, Quality, TrackFeatures, Transition, Weights
from .optimizer import CostModel

SMOOTH_BELOW = 0.25
OK_BELOW = 0.6


def evaluate(
    order: Sequence[int],
    tracks: Sequence[TrackFeatures],
    targets: Sequence[float],
    weights: Weights | None = None,
    target_colors: Sequence[str | None] | None = None,
) -> FlowReport:
    weights = weights or Weights()
    model = CostModel(tracks, targets, weights, target_colors)
    if model.size == 0:
        return FlowReport(score=0, transitions=[])

    score = round(100 * (1 - model.total(order) / model.worst_possible()))
    transitions = [_transition(model, order, slot) for slot in range(len(order) - 1)]
    return FlowReport(score=max(0, min(100, score)), transitions=transitions)


def _transition(model: CostModel, order: Sequence[int], slot: int) -> Transition:
    a, b = order[slot], order[slot + 1]
    harmonic, bpm = float(model.harmonic[a, b]), float(model.bpm[a, b])
    mix = (model.weights.harmonic * harmonic + model.weights.bpm * bpm) / (model.weights.harmonic + model.weights.bpm)
    quality = Quality.SMOOTH if mix < SMOOTH_BELOW else Quality.OK if mix < OK_BELOW else Quality.ROUGH
    return Transition(
        from_position=slot + 1,
        to_position=slot + 2,
        harmonic_cost=round(harmonic, 3),
        bpm_cost=round(bpm, 3),
        energy_cost=round(float(model.energy[b, slot + 1]), 3),
        quality=quality,
    )
