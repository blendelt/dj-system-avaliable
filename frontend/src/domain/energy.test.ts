import { describe, expect, it } from "vitest";
import { energyAt, formatClock, slotStart } from "./energy";

describe("energia", () => {
  it("interpola entre os pontos", () => {
    expect(energyAt([2, 6, 10], 0)).toBe(2);
    expect(energyAt([2, 6, 10], 0.25)).toBeCloseTo(4);
    expect(energyAt([2, 6, 10], 1)).toBe(10);
    expect(energyAt([2, 6, 10], 3)).toBe(10);
  });

  it("calcula o relógio do set", () => {
    expect(slotStart(2, 10, 60)).toBe(12);
    expect(formatClock(75)).toBe("1:15");
    expect(formatClock(5)).toBe("0:05");
  });
});
