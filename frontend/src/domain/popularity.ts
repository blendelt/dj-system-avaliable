import type { Brief, Popularity, PopularityMix } from "./types";

/** Ordem fixa dos tipos: a mesma do backend (desempate do arredondamento). */
export const TIERS: Popularity[] = ["known", "middle", "rare"];

export const TIER_LABELS: Record<Popularity, { plural: string; singular: string; hint: string }> = {
  known: { plural: "Conhecidas", singular: "conhecida", hint: "charts, labels grandes, muito tocadas" },
  middle: { plural: "Medianas", singular: "mediana", hint: "labels médias, fora dos charts principais" },
  rare: { plural: "Raras", singular: "rara", hint: "labels pequenas, Bandcamp, poucas reproduções" },
};

/** Misturas prontas, em porcentagem (conhecidas / medianas / raras). */
export const POPULARITY_PRESETS: Record<string, PopularityMix> = {
  "Seguro pra pista": { known: 60, middle: 30, rare: 10 },
  Equilibrado: { known: 30, middle: 40, rare: 30 },
  Digger: { known: 10, middle: 30, rare: 60 },
  "Só raridades": { known: 0, middle: 20, rare: 80 },
};

export const BALANCED_MIX = POPULARITY_PRESETS.Equilibrado!;

/** Quantas faixas cabem no set: uma a cada ~6 minutos, entre 4 e 24 (igual ao SlotPlanner do backend). */
export function trackCountFor(durationMinutes: number): number {
  return Math.max(4, Math.min(24, Math.round(durationMinutes / 6)));
}

/**
 * Pesos → quantidades que somam exatamente {@code trackCount} (método do maior resto, igual ao
 * PopularityMix.distribute do backend, para a tela mostrar o mesmo que o Claude vai receber).
 */
export function distribute(mix: PopularityMix, trackCount: number): PopularityMix {
  const total = mix.known + mix.middle + mix.rare;
  if (total <= 0) return distribute(BALANCED_MIX, trackCount);
  const counts: PopularityMix = { known: 0, middle: 0, rare: 0 };
  let assigned = 0;
  for (const tier of TIERS) {
    counts[tier] = Math.floor((mix[tier] * trackCount) / total);
    assigned += counts[tier];
  }
  const byRemainder = [...TIERS].sort(
    (a, b) => ((mix[b] * trackCount) % total) - ((mix[a] * trackCount) % total) || TIERS.indexOf(a) - TIERS.indexOf(b),
  );
  for (let i = 0; assigned < trackCount; i++, assigned++) counts[byRemainder[i % 3]!] += 1;
  return counts;
}

/** Vizinhos na escala de popularidade: é deles que um tipo pega ou para eles que devolve uma faixa. */
const NEIGHBOURS: Record<Popularity, Popularity[]> = {
  known: ["middle", "rare"],
  middle: ["known", "rare"],
  rare: ["middle", "known"],
};

/**
 * Soma ou tira uma faixa de um tipo sem mudar o total: o "+" pega do vizinho mais próximo que
 * tenha faixa; o "−" devolve para o vizinho mais próximo (nas medianas, para o lado com menos).
 */
export function bump(counts: PopularityMix, tier: Popularity, delta: 1 | -1): PopularityMix {
  if (delta === 1) {
    const candidates = tier === "middle" ? sortByCount(NEIGHBOURS.middle, counts, "desc") : NEIGHBOURS[tier];
    const donor = candidates.find((t) => counts[t] > 0);
    return donor ? { ...counts, [tier]: counts[tier] + 1, [donor]: counts[donor] - 1 } : counts;
  }
  if (counts[tier] === 0) return counts;
  const receiver = tier === "middle" ? sortByCount(NEIGHBOURS.middle, counts, "asc")[0]! : NEIGHBOURS[tier][0]!;
  return { ...counts, [tier]: counts[tier] - 1, [receiver]: counts[receiver] + 1 };
}

export const canBump = (counts: PopularityMix, tier: Popularity, delta: 1 | -1) =>
  bump(counts, tier, delta) !== counts;

function sortByCount(tiers: Popularity[], counts: PopularityMix, order: "asc" | "desc"): Popularity[] {
  return [...tiers].sort((a, b) => (order === "asc" ? counts[a] - counts[b] : counts[b] - counts[a]));
}

/** Nome da mistura pronta que dá exatamente essas quantidades, se houver. */
export function matchingPreset(counts: PopularityMix, trackCount: number): string | null {
  for (const [name, preset] of Object.entries(POPULARITY_PRESETS)) {
    const expected = distribute(preset, trackCount);
    if (TIERS.every((t) => expected[t] === counts[t])) return name;
  }
  return null;
}

type LegacyBrief = Omit<Brief, "popularity" | "colorJourney"> & {
  popularity?: PopularityMix;
  discovery?: string;
  colorJourney?: Brief["colorJourney"];
};

/**
 * Completa briefings salvos por versões antigas: "discovery" vira a mistura equivalente
 * e a jornada de cores, que não existia, fica livre.
 */
export function normalizeBrief(brief: LegacyBrief): Brief {
  const colorJourney = brief.colorJourney ?? [];
  if (brief.popularity) return { ...(brief as Brief), colorJourney };
  const { discovery, ...rest } = brief;
  const popularity =
    discovery === "KNOWN" ? POPULARITY_PRESETS["Seguro pra pista"]!
      : discovery === "UNDERGROUND" ? POPULARITY_PRESETS.Digger!
        : BALANCED_MIX;
  return { ...rest, popularity: { ...popularity }, colorJourney };
}
