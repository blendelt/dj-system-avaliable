"""Custos normalizados (0 = perfeito, 1 = ruim) usados pelo otimizador e pela avaliação."""

from __future__ import annotations

from .camelot import CamelotKey

UNKNOWN_HARMONIC = 0.5
UNKNOWN_BPM = 0.3
UNKNOWN_ENERGY = 0.3
UNKNOWN_COLOR = 0.4
COMFORTABLE_PITCH = 0.06  # até ~6% de ajuste de pitch soa natural
ENERGY_TOLERANCE = 4.0


def harmonic_cost(a: CamelotKey | None, b: CamelotKey | None) -> float:
    """Regras da roda Camelot: mesmo tom e vizinhos são suaves; saltos longos, ásperos."""
    if a is None or b is None:
        return UNKNOWN_HARMONIC
    distance = a.wheel_distance(b)
    same_mode = a.minor == b.minor
    if distance == 0:
        return 0.0 if same_mode else 0.15  # mesmo tom ou relativo maior/menor
    if distance == 1:
        return 0.15 if same_mode else 0.5  # vizinho; diagonal é mais arriscado
    if distance == 2 and same_mode:
        return 0.45  # "energy boost" de dois passos
    return 1.0


def bpm_cost(a: float | None, b: float | None) -> float:
    """Diferença relativa de BPM; 6% ou mais já é uma transição difícil."""
    if not a or not b:
        return UNKNOWN_BPM
    relative = abs(a - b) / min(a, b)
    return min(relative / COMFORTABLE_PITCH, 1.0)


def color_cost(color: str | None, target: str | None) -> float:
    """Faixa fora da cor pedida para o trecho custa caro; sem jornada (target None), não custa nada."""
    if target is None:
        return 0.0
    if color is None:
        return UNKNOWN_COLOR
    return 0.0 if color == target else 1.0


def energy_cost(energy: float | None, target: float) -> float:
    """Distância entre a energia da faixa e a energia que a curva pede naquele slot."""
    if energy is None:
        return UNKNOWN_ENERGY
    return min(abs(energy - target) / ENERGY_TOLERANCE, 1.0)
