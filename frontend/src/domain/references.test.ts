import { describe, expect, it } from "vitest";
import { includesReference, MAX_IN_BRIEF, toggleReference, unsaved } from "./references";

describe("biblioteca de referências", () => {
  it("compara sem diferença de maiúsculas e espaços", () => {
    expect(includesReference(["Mind Against"], "  mind   AGAINST ")).toBe(true);
    expect(includesReference(["Âme"], "Ame")).toBe(false);
  });

  it("liga e desliga no briefing sem duplicar", () => {
    expect(toggleReference(["Âme"], "Innellea")).toEqual(["Âme", "Innellea"]);
    expect(toggleReference(["Âme", "Innellea"], "innellea")).toEqual(["Âme"]);
  });

  it("não passa do limite do briefing", () => {
    const full = Array.from({ length: MAX_IN_BRIEF }, (_, i) => `Artista ${i}`);
    expect(toggleReference(full, "Mais um")).toBe(full);
  });

  it("acha o que ainda não foi salvo", () => {
    expect(unsaved(["Âme", "Barac", "innellea"], ["Innellea", "Âme"])).toEqual(["Barac"]);
  });
});
