import { COLOR_ORDER, COLORS, JOURNEY_PRESETS, journeyForSlots } from "../domain/colors";
import { trackCountFor } from "../domain/popularity";
import type { TrackColor } from "../domain/types";

interface Props {
  journey: TrackColor[];
  durationMinutes: number;
  onChange: (journey: TrackColor[]) => void;
}

const MAX_STEPS = 12;
const same = (a: TrackColor[], b: TrackColor[]) => a.length === b.length && a.every((c, i) => c === b[i]);

/** Ordem das atmosferas no set. Vazia = o Claude escolhe as cores e só classifica. */
export function ColorJourneyField({ journey, durationMinutes, onChange }: Props) {
  const preset = journey.length === 0 ? "Livre"
    : Object.entries(JOURNEY_PRESETS).find(([, colors]) => same(colors, journey))?.[0] ?? "Personalizada";
  const slots = journeyForSlots(journey, trackCountFor(durationMinutes));

  const move = (index: number, delta: number) => {
    const target = index + delta;
    if (target < 0 || target >= journey.length) return;
    const next = [...journey];
    [next[index], next[target]] = [next[target]!, next[index]!];
    onChange(next);
  };

  return (
    <div className="field">
      <div className="mixhead">
        <label htmlFor="journey-preset" className="lbl">
          Jornada de cores <span className="hint">— a ordem das atmosferas no set</span>
        </label>
        <select id="journey-preset" value={preset}
          onChange={(e) => onChange(e.target.value === "Livre" ? [] : [...(JOURNEY_PRESETS[e.target.value] ?? journey)])}>
          <option value="Livre">Livre</option>
          {Object.keys(JOURNEY_PRESETS).map((name) => <option key={name} value={name}>{name}</option>)}
          <option value="Personalizada" disabled>Personalizada</option>
        </select>
      </div>

      {journey.length > 0 ? (
        <ol className="journey" aria-label="Jornada de cores">
          {journey.map((color, i) => (
            <li key={`${color}-${i}`} className="jstep" style={{ ["--c" as string]: COLORS[color].hex }}>
              <span className="jdot" aria-hidden="true" />
              <span title={COLORS[color].mood}>{COLORS[color].label}</span>
              <button type="button" aria-label={`Mover ${COLORS[color].label} para antes`} disabled={i === 0}
                onClick={() => move(i, -1)}>‹</button>
              <button type="button" aria-label={`Mover ${COLORS[color].label} para depois`} disabled={i === journey.length - 1}
                onClick={() => move(i, 1)}>›</button>
              <button type="button" aria-label={`Tirar ${COLORS[color].label}`}
                onClick={() => onChange(journey.filter((_, j) => j !== i))}>×</button>
            </li>
          ))}
        </ol>
      ) : (
        <p className="hint">Livre: o Claude escolhe as cores pela sensação e marca a cor e as estrelas de cada faixa.</p>
      )}

      <div className="palette" aria-label="Adicionar cor à jornada">
        {COLOR_ORDER.map((color) => (
          <button key={color} type="button" className="chip swatch" style={{ ["--c" as string]: COLORS[color].hex }}
            title={COLORS[color].mood} disabled={journey.length >= MAX_STEPS}
            onClick={() => onChange([...journey, color])}>
            <span className="jdot" aria-hidden="true" /> {COLORS[color].label}
          </button>
        ))}
      </div>

      {slots.length > 0 && (
        <div className="jstrip" role="img"
          aria-label={`Cores por faixa: ${slots.map((c) => COLORS[c].label).join(", ")}`}>
          {slots.map((color, i) => <i key={i} style={{ background: COLORS[color].hex }} title={`Faixa ${i + 1}: ${COLORS[color].label}`} />)}
        </div>
      )}
    </div>
  );
}
