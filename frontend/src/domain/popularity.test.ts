import { describe, expect, it } from "vitest";
import { BALANCED_MIX, bump, canBump, distribute, matchingPreset, POPULARITY_PRESETS, trackCountFor, normalizeBrief } from "./popularity";
import type { PopularityMix } from "./types";

const sum = (m: PopularityMix) => m.known + m.middle + m.rare;

describe("mix de popularidade", () => {
  it("arredonda igual ao backend (maior resto, desempate conhecidas → medianas → raras)", () => {
    expect(distribute(BALANCED_MIX, 12)).toEqual({ known: 4, middle: 5, rare: 3 });
    expect(distribute({ known: 0, middle: 20, rare: 80 }, 12)).toEqual({ known: 0, middle: 2, rare: 10 });
    expect(distribute({ known: 3, middle: 5, rare: 4 }, 12)).toEqual({ known: 3, middle: 5, rare: 4 });
  });

  it("sempre fecha no total de faixas", () => {
    for (const preset of Object.values(POPULARITY_PRESETS)) {
      for (let n = 4; n <= 24; n++) expect(sum(distribute(preset, n))).toBe(n);
    }
  });

  it("calcula o número de faixas como o SlotPlanner", () => {
    expect(trackCountFor(15)).toBe(4);
    expect(trackCountFor(60)).toBe(10);
    expect(trackCountFor(120)).toBe(20);
    expect(trackCountFor(360)).toBe(24);
  });

  it("+ e − mudam um tipo sem mudar o total, trocando com o vizinho", () => {
    const start = { known: 3, middle: 5, rare: 4 };
    expect(bump(start, "known", 1)).toEqual({ known: 4, middle: 4, rare: 4 });
    expect(bump(start, "rare", -1)).toEqual({ known: 3, middle: 6, rare: 3 });
    expect(bump(start, "middle", -1)).toEqual({ known: 4, middle: 4, rare: 4 });
    expect(bump({ known: 0, middle: 0, rare: 12 }, "known", 1)).toEqual({ known: 1, middle: 0, rare: 11 });
    expect(canBump({ known: 12, middle: 0, rare: 0 }, "known", 1)).toBe(false);
    expect(canBump({ known: 0, middle: 6, rare: 6 }, "known", -1)).toBe(false);
  });

  it("reconhece a mistura pronta e converte briefings antigos", () => {
    expect(matchingPreset(distribute(POPULARITY_PRESETS.Digger!, 20), 20)).toBe("Digger");
    expect(matchingPreset({ known: 7, middle: 7, rare: 6 }, 20)).toBeNull();
    const old = { mood: "", genres: [], referenceArtists: [], referenceTracks: [], durationMinutes: 60,
      bpmMin: 120, bpmMax: 126, curve: [3, 8], discovery: "UNDERGROUND" };
    expect(normalizeBrief(old).popularity).toEqual(POPULARITY_PRESETS.Digger);
    expect("discovery" in normalizeBrief(old)).toBe(false);
    expect(normalizeBrief(old).colorJourney).toEqual([]);
  });
});
