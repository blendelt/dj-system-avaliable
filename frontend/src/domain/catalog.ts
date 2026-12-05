import type { Brief } from "./types";

export const GENRES = [
  "House", "Deep House", "Organic House", "Afro House", "Melodic House", "Melodic Techno",
  "Progressive", "Techno", "Hard Techno", "Minimal", "Minimal House", "Minimal Romeno", "Minimal / Deep Tech",
  "Tech House", "Indie Dance",
  "Nu-Disco / Disco", "Breaks", "Drum & Bass", "Trance", "Downtempo", "Brasilidades",
] as const;

export const CURVE_PRESETS: Record<string, number[]> = {
  "Warm-up": [2.5, 3.5, 4.5, 5.5, 6, 6.5],
  "Peak time": [6, 7, 8, 9, 9.5, 9],
  "Montanha-russa": [4, 7, 5, 8.5, 6, 9],
  Jornada: [3, 4.5, 6.5, 8, 9.5, 7],
  Closing: [8, 8.5, 7, 6, 4.5, 3],
};

export const IDEAS = [
  "Pôr do sol na praia, nostálgico mas dançante, calor subindo",
  "Galpão às 4h, hipnótico, escuro e mental",
  "Jantar elegante que vira pista, groove sofisticado",
  "Afterhours de domingo, eufórico e emotivo, mãos pro alto",
];

export const DEFAULT_BRIEF: Brief = {
  mood: "",
  genres: ["Melodic Techno"],
  referenceArtists: [],
  referenceTracks: [],
  durationMinutes: 120,
  bpmMin: 120,
  bpmMax: 126,
  popularity: { known: 30, middle: 40, rare: 30 },
  curve: [...CURVE_PRESETS.Jornada!],
  colorJourney: [],
};
