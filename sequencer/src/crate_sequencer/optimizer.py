"""Ordena o set: encaixa as faixas na curva de energia e suaviza as transições.

Estratégia (determinística):
1. Atribuição ótima pela energia e, se houver jornada de cores, pela cor de cada trecho
   (algoritmo húngaro, ``scipy.optimize.linear_sum_assignment``).
2. Busca local: trocas de pares e inversões de trechos (2-opt) enquanto o custo total cair,
   agora considerando também tom (Camelot) e BPM entre vizinhas.
"""

from __future__ import annotations

from collections.abc import Sequence

import numpy as np
from scipy.optimize import linear_sum_assignment

from .costs import bpm_cost, color_cost, energy_cost, harmonic_cost
from .model import TrackFeatures, Weights

MAX_PASSES = 50
EPSILON = 1e-9


class CostModel:
    """Pré-calcula as matrizes de custo para avaliar qualquer ordem em O(n)."""

    def __init__(
        self,
        tracks: Sequence[TrackFeatures],
        targets: Sequence[float],
        weights: Weights,
        target_colors: Sequence[str | None] | None = None,
    ) -> None:
        if len(tracks) != len(targets):
            raise ValueError("Uma energia-alvo por faixa")
        if target_colors is not None and len(target_colors) != len(targets):
            raise ValueError("Uma cor-alvo por faixa")
        self.weights = weights
        self.size = len(tracks)
        # energy[i, s]: faixa i no slot s
        self.energy = np.array([[energy_cost(t.energy, target) for target in targets] for t in tracks])
        # color[i, s]: faixa i fora da cor do slot s (zero quando não há jornada)
        colors = list(target_colors) if target_colors is not None else [None] * len(targets)
        self.has_colors = any(c is not None for c in colors)
        self.color = np.array([[color_cost(t.color, c) for c in colors] for t in tracks]).reshape(len(tracks), len(colors))
        # encaixe de cada faixa em cada slot: energia + cor
        self.fit = weights.energy * self.energy + weights.color * self.color
        self.harmonic = np.array([[harmonic_cost(a.key, b.key) for b in tracks] for a in tracks])
        self.bpm = np.array([[bpm_cost(a.bpm, b.bpm) for b in tracks] for a in tracks])
        self.pair = weights.harmonic * self.harmonic + weights.bpm * self.bpm

    def total(self, order: Sequence[int]) -> float:
        fit = sum(self.fit[track, slot] for slot, track in enumerate(order))
        flow = sum(self.pair[order[i], order[i + 1]] for i in range(len(order) - 1))
        return fit + flow

    def worst_possible(self) -> float:
        fit = (self.weights.energy + (self.weights.color if self.has_colors else 0.0)) * self.size
        return fit + (self.weights.harmonic + self.weights.bpm) * max(self.size - 1, 0)


class SetOptimizer:
    def __init__(self, weights: Weights | None = None) -> None:
        self.weights = weights or Weights()

    def sequence(
        self,
        tracks: Sequence[TrackFeatures],
        targets: Sequence[float],
        target_colors: Sequence[str | None] | None = None,
    ) -> list[int]:
        """Devolve a ordem de execução como índices das faixas recebidas."""
        model = CostModel(tracks, targets, self.weights, target_colors)
        if model.size <= 1:
            return list(range(model.size))
        return self._local_search(model, self._energy_assignment(model))

    @staticmethod
    def _energy_assignment(model: CostModel) -> list[int]:
        track_idx, slot_idx = linear_sum_assignment(model.fit)
        order = [0] * model.size
        for track, slot in zip(track_idx, slot_idx, strict=True):
            order[slot] = int(track)
        return order

    @staticmethod
    def _local_search(model: CostModel, order: list[int]) -> list[int]:
        best = model.total(order)
        n = model.size
        for _ in range(MAX_PASSES):
            improved = False
            for i in range(n - 1):
                for j in range(i + 1, n):
                    for candidate in (_swapped(order, i, j), _reversed(order, i, j)):
                        cost = model.total(candidate)
                        if cost < best - EPSILON:
                            order, best, improved = candidate, cost, True
            if not improved:
                break
        return order


def _swapped(order: list[int], i: int, j: int) -> list[int]:
    result = order.copy()
    result[i], result[j] = result[j], result[i]
    return result


def _reversed(order: list[int], i: int, j: int) -> list[int]:
    return order[:i] + order[i : j + 1][::-1] + order[j + 1 :]
