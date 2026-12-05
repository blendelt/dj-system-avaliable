import { COLORS } from "./colors";
import type { Track } from "./types";

/** Tracklist em texto, para colar em notas, mensagens ou no software de DJ. */
export function tracklistText(title: string, tracks: Track[]): string {
  const lines = tracks.map((t, i) => {
    const tech = t.bpm ? ` [${t.bpm} BPM${t.key ? ` · ${t.key}` : ""}]` : "";
    const vibe = [t.stars ? "★".repeat(t.stars) : "", t.color ? COLORS[t.color].label : ""].filter(Boolean).join(" ");
    return `${String(i + 1).padStart(2, "0")}. ${t.artist} – ${t.title}${tech}${vibe ? ` ${vibe}` : ""}`;
  });
  return [title, ...lines].join("\n");
}

/** Filtro da lista de playlists: nome, vertentes, sensação, artistas ou faixas. */
export function matchesQuery(query: string, fields: Array<string | null | undefined>): boolean {
  const normalize = (s: string) => s.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
  const terms = normalize(query).split(/\s+/).filter(Boolean);
  if (!terms.length) return true;
  const haystack = normalize(fields.filter(Boolean).join(" "));
  return terms.every((term) => haystack.includes(term));
}
