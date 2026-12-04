"""Notação Camelot (1A–12B): a roda de tons que DJs usam para mixagem harmônica."""

from __future__ import annotations

import re
from dataclasses import dataclass

_NOTATION = re.compile(r"^\s*(1[0-2]|[1-9])\s*([ABab])\s*$")


@dataclass(frozen=True, slots=True)
class CamelotKey:
    number: int
    minor: bool  # A = menor, B = maior

    def __post_init__(self) -> None:
        if not 1 <= self.number <= 12:
            raise ValueError("Número Camelot precisa estar entre 1 e 12")

    @classmethod
    def parse(cls, raw: str | None) -> CamelotKey | None:
        """Lê '8A', '11b'...; devolve None para qualquer coisa inválida."""
        if not raw:
            return None
        match = _NOTATION.match(raw)
        if not match:
            return None
        return cls(int(match.group(1)), match.group(2).upper() == "A")

    def wheel_distance(self, other: CamelotKey) -> int:
        """Distância na roda (0–6), ignorando o modo."""
        diff = abs(self.number - other.number)
        return min(diff, 12 - diff)

    def __str__(self) -> str:
        return f"{self.number}{'A' if self.minor else 'B'}"
