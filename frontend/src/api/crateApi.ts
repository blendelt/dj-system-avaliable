import type { Brief, Crate, Flow, ProgressEvent, Track } from "../domain/types";
import { apiHeaders } from "./http";
import { postWithProgress } from "./sse";

type OnProgress = (event: ProgressEvent) => void;

export function generateCrate(brief: Brief, onProgress: OnProgress, signal: AbortSignal): Promise<Crate> {
  return postWithProgress<Crate>("/api/crates", brief, onProgress, signal);
}

export interface ReplacementRequest {
  brief: Brief;
  targetEnergy: number;
  previous: Track | null;
  next: Track | null;
  exclusions: string[];
  /** Popularidade do slot: a substituta deve ser do mesmo tipo da faixa que sai. */
  popularity: Track["popularity"];
  /** Estrelas e cor do slot: a substituta mantém o momento e a atmosfera da faixa que sai. */
  stars: Track["stars"];
  color: Track["color"];
}

export function replaceTrack(request: ReplacementRequest, onProgress: OnProgress, signal: AbortSignal): Promise<Track> {
  return postWithProgress<Track>("/api/crates/replacement", request, onProgress, signal);
}

/** Reavalia a fluidez na ordem atual; sem motor de set, devolve available=false. */
export async function scoreFlow(brief: Brief, tracks: Track[]): Promise<Flow> {
  const response = await fetch("/api/crates/flow", {
    method: "POST",
    headers: apiHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ brief, tracks }),
  });
  if (!response.ok) return { available: false, score: 0, transitions: [] };
  return (await response.json()) as Flow;
}

export const displayName = (t: Track) => `${t.artist} – ${t.title}`;
