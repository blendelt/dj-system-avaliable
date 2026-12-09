export type ReferenceKind = "artist" | "track";

/** Artistas e faixas guardados para reusar em sets futuros, em ordem alfabética. */
export interface ReferenceLibrary {
  artists: string[];
  tracks: string[];
}

export const EMPTY_LIBRARY: ReferenceLibrary = { artists: [], tracks: [] };

/** Máximo de referências de cada tipo num briefing (mesmo limite da API). */
export const MAX_IN_BRIEF = 20;

/** Mesma regra do backend: sem diferença de maiúsculas e de espaços repetidos. */
export const referenceKey = (value: string) => value.trim().replace(/\s+/g, " ").toLocaleLowerCase("pt-BR");

export const sameReference = (a: string, b: string) => referenceKey(a) === referenceKey(b);

export const includesReference = (list: string[], value: string) => list.some((item) => sameReference(item, value));

/** Liga/desliga uma referência salva no briefing, sem duplicar nem passar do limite. */
export function toggleReference(inBrief: string[], value: string): string[] {
  if (includesReference(inBrief, value)) return inBrief.filter((item) => !sameReference(item, value));
  return inBrief.length >= MAX_IN_BRIEF ? inBrief : [...inBrief, value];
}

/** Referências do briefing que ainda não estão na biblioteca. */
export const unsaved = (inBrief: string[], saved: string[]) => inBrief.filter((value) => !includesReference(saved, value));
