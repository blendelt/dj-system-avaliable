import { GENRES } from "../domain/catalog";
import type { Brief } from "../domain/types";
import { ColorJourneyField } from "./ColorJourneyField";
import { PopularityMixField } from "./PopularityMixField";
import { TagInput } from "./TagInput";

interface Props {
  brief: Brief;
  onChange: (brief: Brief) => void;
}

/** Sensação, vertentes, referências, mix de popularidade e jornada de cores. */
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

      <PopularityMixField mix={brief.popularity} durationMinutes={brief.durationMinutes}
        onChange={(popularity) => set("popularity", popularity)} />

      <ColorJourneyField journey={brief.colorJourney} durationMinutes={brief.durationMinutes}
        onChange={(colorJourney) => set("colorJourney", colorJourney)} />
    </div>
  );
}
