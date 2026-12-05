import type { TrackColor } from "./types";

/** O código de cores do DJ: cada cor é uma atmosfera. Mesma ordem e nomes da API. */
export const COLORS: Record<TrackColor, { label: string; hex: string; mood: string }> = {
  purple: { label: "Roxo", hex: "#a77bff", mood: "Hipnose, fantasia, espaço e sons elementais" },
  pink: { label: "Rosa", hex: "#ff7eb9", mood: "Savana, floresta, África, batuques, animais e safari" },
  orange: { label: "Laranja", hex: "#ff9b3d", mood: "Indústria, máquinas, fábricas e automóveis, com groove para crescer" },
  red: { label: "Vermelho", hex: "#ff4a4a", mood: "Pedrada: muito groove, impacto e pista fazendo careta" },
  aqua: { label: "Aqua", hex: "#3fd8c6", mood: "Emoção, amanhecer, elegância, vitória, esperança e encerramento" },
  green: { label: "Verde", hex: "#72d872", mood: "Super trunfo: vocal ou sample famoso, nostalgia, para cantar junto" },
  blue: { label: "Azul", hex: "#4f8cff", mood: "Trevas, apocalipse, guerra, doidera, tensão e suspense" },
};

/** Ordem só de exibição (paleta e legenda), a mesma das definições: não sugere sequência para o set. */
export const COLOR_ORDER: TrackColor[] = ["purple", "pink", "orange", "red", "aqua", "green", "blue"];

/** Jornadas prontas, só como atalho; a jornada é sempre escolha do DJ. */
export const JOURNEY_PRESETS: Record<string, TrackColor[]> = {
  "Hipnose ao pico": ["purple", "orange", "red"],
  "Trevas e catarse": ["purple", "blue", "red", "aqua"],
};

export const STAR_MEANING: Record<number, string> = {
  1: "Warmup, lenta ou lenta com groove; abertura",
  2: "Warmup mais movimentado; início para meio",
  3: "Pista, groove intenso e mais acelerada; meio para meio-final",
  4: "Energia alta (128–140 BPM); meio-final e final",
};

/** Cor de cada slot: o set dividido em trechos iguais, um por cor (mesma regra do backend). */
export function journeyForSlots(journey: TrackColor[], count: number): TrackColor[] {
  if (!journey.length || count < 1) return [];
  return Array.from({ length: count }, (_, i) => {
    const index = Math.floor(((i + 0.5) / count) * journey.length);
    return journey[Math.max(0, Math.min(journey.length - 1, index))]!;
  });
}

/** Estrelas esperadas para a energia da curva (mesma regra do backend). */
export function starsForEnergy(energy: number): number {
  return energy < 4 ? 1 : energy < 6 ? 2 : energy < 8 ? 3 : 4;
}

export const starsText = (stars: number) => "★".repeat(stars) + "☆".repeat(4 - stars);
