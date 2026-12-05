"""API HTTP do motor de set (FastAPI). Só traduz JSON ↔ domínio."""

from __future__ import annotations

from typing import Annotated, Literal

from fastapi import FastAPI
from pydantic import BaseModel, ConfigDict, Field, model_validator
from pydantic.alias_generators import to_camel

from .camelot import CamelotKey
from .model import FlowReport, TrackFeatures
from .optimizer import SetOptimizer
from .scoring import evaluate

MAX_TRACKS = 40

Color = Literal["purple", "pink", "orange", "red", "aqua", "green", "blue"]


class _Camel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class TrackIn(_Camel):
    energy: Annotated[float, Field(ge=0, le=10)] | None = None
    bpm: Annotated[float, Field(ge=40, le=250)] | None = None
    key: Annotated[str, Field(max_length=4)] | None = None
    color: Color | None = None

    def to_domain(self) -> TrackFeatures:
        return TrackFeatures(energy=self.energy, bpm=self.bpm, key=CamelotKey.parse(self.key), color=self.color)


class SetRequest(_Camel):
    tracks: Annotated[list[TrackIn], Field(min_length=1, max_length=MAX_TRACKS)]
    target_energies: Annotated[list[Annotated[float, Field(ge=0, le=10)]], Field(min_length=1, max_length=MAX_TRACKS)]
    # jornada de cores: a cor de cada slot (null = livre); ausente = sem jornada
    target_colors: Annotated[list[Color | None], Field(max_length=MAX_TRACKS)] | None = None

    @model_validator(mode="after")
    def one_target_per_track(self) -> SetRequest:
        if len(self.tracks) != len(self.target_energies):
            raise ValueError("Envie uma energia-alvo por faixa")
        if self.target_colors is not None and len(self.target_colors) != len(self.tracks):
            raise ValueError("Envie uma cor-alvo por faixa")
        return self

    def features(self) -> list[TrackFeatures]:
        return [t.to_domain() for t in self.tracks]


class TransitionOut(_Camel):
    from_position: int
    to_position: int
    harmonic_cost: float
    bpm_cost: float
    energy_cost: float
    quality: str


class FlowOut(_Camel):
    score: int
    transitions: list[TransitionOut]

    @classmethod
    def from_domain(cls, report: FlowReport) -> FlowOut:
        return cls(
            score=report.score,
            transitions=[
                TransitionOut(
                    from_position=t.from_position,
                    to_position=t.to_position,
                    harmonic_cost=t.harmonic_cost,
                    bpm_cost=t.bpm_cost,
                    energy_cost=t.energy_cost,
                    quality=t.quality.value,
                )
                for t in report.transitions
            ],
        )


class SequenceOut(_Camel):
    order: list[int]
    flow: FlowOut


def create_app(optimizer: SetOptimizer | None = None) -> FastAPI:
    optimizer = optimizer or SetOptimizer()
    app = FastAPI(title="Crate Sequencer", version="0.1.0")

    @app.get("/health")
    def health() -> dict[str, str]:
        return {"status": "ok"}

    @app.post("/v1/sequence", response_model=SequenceOut, response_model_by_alias=True)
    def sequence(request: SetRequest) -> SequenceOut:
        tracks = request.features()
        order = optimizer.sequence(tracks, request.target_energies, request.target_colors)
        report = evaluate(order, tracks, request.target_energies, optimizer.weights, request.target_colors)
        return SequenceOut(order=order, flow=FlowOut.from_domain(report))

    @app.post("/v1/score", response_model=FlowOut, response_model_by_alias=True)
    def score(request: SetRequest) -> FlowOut:
        tracks = request.features()
        report = evaluate(
            list(range(len(tracks))), tracks, request.target_energies, optimizer.weights, request.target_colors
        )
        return FlowOut.from_domain(report)

    return app


app = create_app()
