import { describe, expect, it } from "vitest";
import { matchesQuery, tracklistText } from "./tracklist";

describe("tracklistText", () => {
  it("numera e mostra BPM e tom quando existem", () => {
    const text = tracklistText("Galpão", [
      { artist: "Âme", title: "Rej", bpm: 122, key: "8A", verified: true, stars: 2, color: "purple" },
      { artist: "Barac", title: "Grayscale", verified: false },
    ]);
    expect(text).toBe("Galpão\n01. Âme – Rej [122 BPM · 8A] ★★ Roxo\n02. Barac – Grayscale");
  });
});

describe("matchesQuery", () => {
  it("ignora acentos e maiúsculas e exige todos os termos", () => {
    expect(matchesQuery("galpao minimal", ["Galpão 4AM", "Minimal Romeno"])).toBe(true);
    expect(matchesQuery("galpao house", ["Galpão 4AM", "Minimal Romeno"])).toBe(false);
    expect(matchesQuery("  ", ["qualquer"])).toBe(true);
  });
});
