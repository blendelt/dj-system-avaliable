import { bump, canBump, distribute, matchingPreset, POPULARITY_PRESETS, TIER_LABELS, TIERS, trackCountFor } from "../domain/popularity";
import type { PopularityMix } from "../domain/types";

interface Props {
  mix: PopularityMix;
  durationMinutes: number;
  onChange: (mix: PopularityMix) => void;
}

const CUSTOM = "custom";

/** Quantas faixas conhecidas, medianas e raras: mistura pronta + ajuste fino que sempre fecha no total. */
export function PopularityMixField({ mix, durationMinutes, onChange }: Props) {
  const total = trackCountFor(durationMinutes);
  const counts = distribute(mix, total);
  const preset = matchingPreset(counts, total);

  return (
    <div className="field" style={{ margin: 0 }}>
      <div className="mixhead">
        <label htmlFor="mixpreset">Mix de popularidade</label>
        <select id="mixpreset" value={preset ?? CUSTOM}
          onChange={(e) => {
            const chosen = POPULARITY_PRESETS[e.target.value];
            if (chosen) onChange(distribute(chosen, total));
          }}>
          {Object.keys(POPULARITY_PRESETS).map((name) => <option key={name} value={name}>{name}</option>)}
          <option value={CUSTOM} disabled>Personalizado</option>
        </select>
      </div>
      <div className="mixrows">
        {TIERS.map((tier) => {
          const label = TIER_LABELS[tier];
          const count = counts[tier];
          return (
            <div className="mixrow" key={tier}>
              <span className="mixname" title={label.hint}>
                {label.plural}
                <small>{label.hint}</small>
              </span>
              <span className={`mixbar pop-${tier}`} aria-hidden="true"><i style={{ width: `${(count / total) * 100}%` }} /></span>
              <span className="mixcount" aria-live="polite">{count} {count === 1 ? "faixa" : "faixas"}</span>
              <span className="mixbtns">
                <button type="button" className="ghost" aria-label={`Menos ${label.plural.toLowerCase()}`}
                  disabled={!canBump(counts, tier, -1)} onClick={() => onChange(bump(counts, tier, -1))}>−</button>
                <button type="button" className="ghost" aria-label={`Mais ${label.plural.toLowerCase()}`}
                  disabled={!canBump(counts, tier, 1)} onClick={() => onChange(bump(counts, tier, 1))}>+</button>
              </span>
            </div>
          );
        })}
      </div>
      <p className="hint mixtotal">{total} faixas no set de {durationMinutes} min</p>
    </div>
  );
}
