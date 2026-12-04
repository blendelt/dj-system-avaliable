import { CURVE_PRESETS } from "../domain/catalog";
import type { Brief, Track } from "../domain/types";
import { EnergyCurveChart } from "./EnergyCurveChart";

interface Props {
  brief: Brief;
  tracks: Track[];
  busy: boolean;
  status: string;
  onChange: (brief: Brief) => void;
  onGenerate: () => void;
  onCancel: () => void;
}

/** Curva, tempo do set, BPM e o botão de gerar. */
export function EnergyCurvePanel({ brief, tracks, busy, status, onChange, onGenerate, onCancel }: Props) {
  const setNumber = (key: "durationMinutes" | "bpmMin" | "bpmMax") => (raw: string) => {
    const value = Number(raw);
    if (Number.isFinite(value) && raw !== "") onChange({ ...brief, [key]: value });
  };

  return (
    <div className="card arc">
      <span className="lbl">
        Curva de energia <span className="hint">— arraste os pontos</span>
      </span>
      <EnergyCurveChart curve={brief.curve} durationMinutes={brief.durationMinutes} tracks={tracks}
        onChange={(curve) => onChange({ ...brief, curve })} />
      <div className="chips presets">
        {Object.entries(CURVE_PRESETS).map(([name, curve]) => (
          <button key={name} type="button" className="chip" onClick={() => onChange({ ...brief, curve: [...curve] })}>
            {name}
          </button>
        ))}
      </div>
      <div className="row">
        <NumberField id="dur" label="Duração (min)" min={15} max={360} step={15} value={brief.durationMinutes} onChange={setNumber("durationMinutes")} />
        <NumberField id="bmin" label="BPM mín." min={60} max={200} value={brief.bpmMin} onChange={setNumber("bpmMin")} />
        <NumberField id="bmax" label="BPM máx." min={60} max={200} value={brief.bpmMax} onChange={setNumber("bpmMax")} />
      </div>
      <div className="go">
        <button className="btn" type="button" disabled={busy} onClick={onGenerate}>Cavar faixas</button>
        {busy && <button className="ghost" type="button" onClick={onCancel}>Cancelar</button>}
        <span className="status" aria-live="polite">{status}</span>
      </div>
    </div>
  );
}

function NumberField(props: { id: string; label: string; min: number; max: number; step?: number; value: number; onChange: (v: string) => void }) {
  return (
    <div>
      <label htmlFor={props.id}>{props.label}</label>
      <input id={props.id} type="number" min={props.min} max={props.max} step={props.step ?? 1}
        defaultValue={props.value} onChange={(e) => props.onChange(e.target.value)} />
    </div>
  );
}
