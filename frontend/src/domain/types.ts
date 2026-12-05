/** Tipos compartilhados com a API do backend (espelham os DTOs Java). */

export type Popularity = "known" | "middle" | "rare";

/** Atmosfera da faixa, pelo código de cores do DJ. */
export type TrackColor = "purple" | "pink" | "orange" | "red" | "aqua" | "green" | "blue";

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
  /** Ordem de cores do set; vazia = cores livres. */
  colorJourney: TrackColor[];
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
  /** Energia e momento do set, de 1 a 4. */
  stars?: number | null;
  color?: TrackColor | null;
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

/** Crate aberto na tela, com o contexto necessário para reabrir. */
export interface StoredCrate extends Crate {
  id: number;
  createdAt: number;
  durationMinutes: number;
  /** Quando o crate veio de uma playlist salva: salvar atualiza essa playlist. */
  playlistId?: string;
}

/** Playlist salva no servidor (GET /api/playlists). Datas em milissegundos. */
export interface Playlist {
  id: string;
  name: string;
  createdAt: number;
  updatedAt: number;
  brief: Brief;
  crate: Crate;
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
  /** Nulos quando não há limite (modo local, ou cota desligada com -1). */
  limit: number | null;
  remaining: number | null;
}

/** GET /api/me: quem está logado, como entrar e quanto da cota de hoje sobrou. */
export interface Account {
  authenticated: boolean;
  mode: "oauth" | "local";
  providers: string[];
  user: { name: string; avatarUrl: string | null; provider: string } | null;
  usage: Allowance[];
}
