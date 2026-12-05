/** Tipos compartilhados com a API do backend (espelham os DTOs Java). */

export type Popularity = "known" | "middle" | "rare";

/** Pesos de faixas conhecidas, medianas e raras (na tela, quantidades que somam o total do set). */
export interface PopularityMix {
  known: number;
  middle: number;
  rare: number;
}

export interface Brief {
  mood: string;
  genres: string[];
  referenceArtists: string[];
  referenceTracks: string[];
  durationMinutes: number;
  bpmMin: number;
  bpmMax: number;
  popularity: PopularityMix;
  curve: number[];
}

export interface Track {
  artist: string;
  title: string;
  label?: string | null;
  releaseYear?: number | null;
  bpm?: number | null;
  key?: string | null;
  energy?: number | null;
  rationale?: string | null;
  transitionTip?: string | null;
  source?: string | null;
  verified: boolean;
  popularity?: Popularity | null;
}

export type TransitionQuality = "smooth" | "ok" | "rough";

export interface Transition {
  fromPosition: number;
  toPosition: number;
  harmonicCost: number;
  bpmCost: number;
  energyCost: number;
  quality: TransitionQuality;
}

export interface Flow {
  available: boolean;
  score: number;
  transitions: Transition[];
}

export interface Crate {
  title: string;
  summary: string;
  tracks: Track[];
  flow: Flow;
}

/** Crate guardado no navegador, com o contexto necessário para reabrir. */
export interface StoredCrate extends Crate {
  id: number;
  createdAt: number;
  durationMinutes: number;
}

export type ProgressEvent =
  | { type: "searching"; query: string }
  | { type: "reading"; host: string }
  | { type: "results"; count: number }
  | { type: "filtering" }
  | { type: "composing" }
  | { type: "sequencing" };

export interface ApiError {
  code: string;
  message: string;
}

export type UsageKind = "crate" | "replacement";

export interface Allowance {
  kind: UsageKind;
  used: number;
  limit: number;
  remaining: number;
}

/** GET /api/me: quem está logado, como entrar e quanto da cota de hoje sobrou. */
export interface Account {
  authenticated: boolean;
  mode: "oauth" | "local";
  providers: string[];
  user: { name: string; avatarUrl: string | null; provider: string } | null;
  usage: Allowance[];
}
