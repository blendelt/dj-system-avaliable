import { GENRES } from "../domain/catalog";
import type { Brief, DiscoveryLevel } from "../domain/types";
import { TagInput } from "./TagInput";

const LEVELS: DiscoveryLevel[] = ["KNOWN", "BALANCED", "UNDERGROUND"];

interface Props {
  brief: Brief;
  onChange: (brief: Brief) => void;
}

/** Sensação, vertentes, referências e nível de descoberta. */
export function BriefingPanel({ brief, onChange }: Props) {
  const set = <K extends keyof Brief>(key: K, value: Brief[K]) => onChange({ ...brief, [key]: value });
  const toggleGenre = (genre: string) =>
    set("genres", brief.genres.includes(genre) ? brief.genres.filter((g) => g !== genre) : [...brief.genres, genre]);

  return (
    <div className="card">
      <div className="field">
        <label htmlFor="mood">
          Sensação e energia <span className="hint">— o que a pista tem que sentir</span>
        </label>
        <textarea id="mood" value={brief.mood} maxLength={2000} onChange={(e) => set("mood", e.target.value)}
          placeholder="Ex.: fim de tarde num rooftop, nostálgico mas com groove, subindo devagar até algo eufórico e quente" />
      </div>

      <div className="field">
        <span className="lbl">
          Vertente <span className="hint">— escolha uma ou mais</span>
        </span>
        <div className="chips">
          {GENRES.map((genre) => (
            <button key={genre} type="button" className="chip" aria-pressed={brief.genres.includes(genre)}
              onClick={() => toggleGenre(genre)}>
              {genre}
            </button>
          ))}
        </div>
      </div>

      <TagInput id="artists" label="Artistas de referência" hint="Enter pra adicionar"
        placeholder="Ex.: Âme, Innellea, Mind Against" values={brief.referenceArtists}
        onChange={(v) => set("referenceArtists", v)} />
      <TagInput id="tracks" label="Faixas de referência" hint="artista – título"
        placeholder="Ex.: Tale Of Us – Nova" values={brief.referenceTracks}
        onChange={(v) => set("referenceTracks", v)} />

      <div className="field" style={{ margin: 0 }}>
        <label htmlFor="discovery">Nível de descoberta</label>
        <input id="discovery" type="range" min={0} max={2} step={1} value={LEVELS.indexOf(brief.discovery)}
          onChange={(e) => set("discovery", LEVELS[Number(e.target.value)] ?? "BALANCED")} />
        <div className="disc">
          <span>Conhecidas</span><span>Equilibrado</span><span>Underground fundo</span>
        </div>
      </div>
    </div>
  );
}
