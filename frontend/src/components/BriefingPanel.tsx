import { GENRES } from "../domain/catalog";
import type { Brief } from "../domain/types";
import type { ReferenceLibraryState } from "../hooks/useReferenceLibrary";
import { ColorJourneyField } from "./ColorJourneyField";
import { PopularityMixField } from "./PopularityMixField";
import { ReferenceField } from "./ReferenceField";

/** Mesmo limite do backend (Brief.MAX_MOOD_LENGTH). */
const MAX_MOOD = 10_000;

interface Props {
  brief: Brief;
  onChange: (brief: Brief) => void;
  /** Biblioteca de referências salvas; null sem login. */
  references: ReferenceLibraryState | null;
}

/** Sensação, vertentes, referências, mix de popularidade e jornada de cores. */
export function BriefingPanel({ brief, onChange, references }: Props) {
  const set = <K extends keyof Brief>(key: K, value: Brief[K]) => onChange({ ...brief, [key]: value });
  const toggleGenre = (genre: string) =>
    set("genres", brief.genres.includes(genre) ? brief.genres.filter((g) => g !== genre) : [...brief.genres, genre]);

  return (
    <div className="card">
      <div className="field">
        <label htmlFor="mood">
          Sensação e energia <span className="hint">— o que a pista tem que sentir</span>
        </label>
        <textarea id="mood" value={brief.mood} maxLength={MAX_MOOD} onChange={(e) => set("mood", e.target.value)}
          aria-describedby="mood-count"
          placeholder="Ex.: fim de tarde num rooftop, nostálgico mas com groove, subindo devagar até algo eufórico e quente" />
        <span id="mood-count" className={`counter${brief.mood.length > MAX_MOOD * 0.9 ? " near" : ""}`}>
          {brief.mood.length.toLocaleString("pt-BR")} / {MAX_MOOD.toLocaleString("pt-BR")}
        </span>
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

      <ReferenceField id="artists" label="Artistas de referência" hint="Enter pra adicionar, ☆ para salvar"
        placeholder="Ex.: Âme, Innellea, Mind Against" values={brief.referenceArtists}
        onChange={(v) => set("referenceArtists", v)} saved={references?.library.artists ?? null}
        onSave={(v) => void references?.save("artist", v)} onForget={(v) => void references?.remove("artist", v)} />
      <ReferenceField id="tracks" label="Faixas de referência" hint="artista – título"
        placeholder="Ex.: Tale Of Us – Nova" values={brief.referenceTracks}
        onChange={(v) => set("referenceTracks", v)} saved={references?.library.tracks ?? null}
        onSave={(v) => void references?.save("track", v)} onForget={(v) => void references?.remove("track", v)} />
      {references?.error && <p className="status" role="alert">{references.error}</p>}

      <PopularityMixField mix={brief.popularity} durationMinutes={brief.durationMinutes}
        onChange={(popularity) => set("popularity", popularity)} />

      <ColorJourneyField journey={brief.colorJourney} durationMinutes={brief.durationMinutes}
        onChange={(colorJourney) => set("colorJourney", colorJourney)} />
    </div>
  );
}
