import { useState } from "react";
import { displayName } from "../api/crateApi";
import { slotStart } from "../domain/energy";
import type { StoredCrate } from "../domain/types";
import type { Activity } from "../hooks/useCrateSession";
import { TrackRow } from "./TrackRow";

interface Props {
  crate: StoredCrate;
  activity: Activity;
  onReplace: (index: number) => void;
  onRemove: (index: number) => void;
  onSave: () => void;
}

/** O crate gerado: cabeçalho, nota de fluidez e a tracklist. */
export function CratePanel({ crate, activity, onReplace, onRemove, onSave }: Props) {
  const [copyLabel, setCopyLabel] = useState("Copiar tracklist");
  const [saved, setSaved] = useState(false);
  const busy = activity.kind !== "idle";
  const count = crate.tracks.length;

  const copy = async () => {
    const text = [crate.title, ...crate.tracks.map((t, i) =>
      `${String(i + 1).padStart(2, "0")}. ${displayName(t)}${t.bpm ? ` [${t.bpm} BPM${t.key ? ` · ${t.key}` : ""}]` : ""}`)].join("\n");
    try {
      await navigator.clipboard.writeText(text);
      setCopyLabel("Copiado ✓");
    } catch {
      setCopyLabel("Não foi possível copiar");
    }
    setTimeout(() => setCopyLabel("Copiar tracklist"), 1800);
  };

  return (
    <div>
      <div className="crate-head">
        <div>
          <h2>{crate.title}</h2>
          {crate.summary && <p>{crate.summary}</p>}
        </div>
        <div className="head-side">
          {crate.flow.available && (
            <div className="flow" title="Fluidez calculada pelo motor de set: energia × curva, tons (Camelot) e BPM">
              <b>{crate.flow.score}</b><span>fluidez</span>
            </div>
          )}
          <button className="ghost" type="button" onClick={copy}>{copyLabel}</button>
          <button className="ghost" type="button" onClick={() => { onSave(); setSaved(true); }}>
            {saved ? "Salvo ✓" : "Salvar crate"}
          </button>
        </div>
      </div>
      <ol className="list">
        {crate.tracks.map((track, i) => (
          <TrackRow key={`${displayName(track)}-${i}`} track={track} index={i}
            startsAt={slotStart(i, count, crate.durationMinutes)}
            transition={crate.flow.available ? crate.flow.transitions.find((t) => t.fromPosition === i + 1) : undefined}
            disabled={busy} replacing={activity.kind === "replacing" && activity.index === i}
            onReplace={() => onReplace(i)} onRemove={() => onRemove(i)} />
        ))}
      </ol>
      <p className="note">
        O Claude pesquisou na web e marcou o que conseguiu confirmar; o motor de set ordenou pela curva, pelos tons e pelo BPM.
        Ouça antes de comprar: BPM e tom podem variar entre lojas.
      </p>
    </div>
  );
}
