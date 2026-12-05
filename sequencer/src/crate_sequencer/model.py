"""Tipos do domínio do motor de set (independentes da API HTTP)."""

from __future__ import annotations

from dataclasses import dataclass
from enum import Enum

from .camelot import CamelotKey


@dataclass(frozen=True, slots=True)
class TrackFeatures:
    """O que importa de uma faixa para ordenar o set. Qualquer campo pode faltar."""

    energy: float | None
    bpm: float | None
    key: CamelotKey | None
    color: str | None = None  # atmosfera (purple, pink, orange, red, aqua, green, blue)


@dataclass(frozen=True, slots=True)
class Weights:
    """Peso de cada critério no custo total."""

    energy: float = 1.0
    harmonic: float = 0.8
    bpm: float = 0.6
    color: float = 0.9  # só conta quando o DJ pediu uma jornada de cores


class Quality(str, Enum):
    SMOOTH = "smooth"
    OK = "ok"
    ROUGH = "rough"


@dataclass(frozen=True, slots=True)
class Transition:
    from_position: int
    to_position: int
    harmonic_cost: float
    bpm_cost: float
    energy_cost: float
    quality: Quality


@dataclass(frozen=True, slots=True)
class FlowReport:
    score: int  # 0–100
    transitions: list[Transition]
