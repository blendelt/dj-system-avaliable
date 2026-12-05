import { describe, expect, it } from "vitest";
import { journeyForSlots, starsForEnergy, starsText } from "./colors";
import type { TrackColor } from "./types";

const SIX: TrackColor[] = ["pink", "purple", "orange", "green", "red", "aqua"];

describe("jornada de cores", () => {
  it("divide o set em trechos iguais, como o backend", () => {
    expect(journeyForSlots(SIX, 12)).toEqual([
      "pink", "pink", "purple", "purple", "orange", "orange", "green", "green", "red", "red", "aqua", "aqua",
    ]);
    expect(journeyForSlots(SIX, 4)).toEqual(["pink", "orange", "green", "aqua"]);
    expect(journeyForSlots([], 10)).toEqual([]);
  });

  it("estrelas seguem a energia do slot", () => {
    expect([2.5, 4.5, 6.5, 8, 10].map(starsForEnergy)).toEqual([1, 2, 3, 4, 4]);
    expect(starsText(3)).toBe("★★★☆");
  });
});
