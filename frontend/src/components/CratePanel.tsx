import { useState } from "react";
import { displayName } from "../api/crateApi";
import { slotStart } from "../domain/energy";
import { tracklistText } from "../domain/tracklist";
import type { StoredCrate } from "../domain/types";
import type { Activity } from "../hooks/useCrateSession";
import { TrackRow } from "./TrackRow";
import { VibeLegend } from "./VibeLegend";

interface Props {
  crate: StoredCrate;
  activity: Activity;
  onReplace: (index: number) => void;
  onRemove: (index: number) => void;
  /** Guarda o crate como playlist (ou atualiza a playlist de onde ele veio). */
  onSave: () => Promise<void>;
  /** O crate veio de uma playlist salva. */
  linked: boolean;
  /** Nada mudou desde o último salvamento. */
  saved: boolean;
}

/** O crate gerado: cabeçalho, nota de fluidez e a tracklist. */
export function CratePanel({ crate, activity, onReplace, onRemove, onSave, linked, saved }: Props) {
  const [copyLabel, setCopyLabel] = useState("Copiar tracklist");
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState("");
  const busy = activity.kind !== "idle";
  const count = crate.tracks.length;

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(tracklistText(crate.title, crate.tracks));
      setCopyLabel("Copiado ✓");
    } catch {
      setCopyLabel("Não foi possível copiar");
    }
    setTimeout(() => setCopyLabel("Copiar tracklist"), 1800);
  };

  const save = async () => {
    setSaving(true);
    setSaveError("");
    try {
      await onSave();
    } catch (e) {
      setSaveError(e instanceof Error ? e.message : "Não deu para salvar.");
    } finally {
      setSaving(false);
    }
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
          <button className="ghost" type="button" disabled={saving || busy || saved} onClick={() => void save()}>
            {saving ? "Salvando…" : saved ? "Salvo ✓" : linked ? "Salvar alterações" : "Salvar playlist"}
          </button>
        </div>
      </div>
      {saveError && <p className="status" role="alert">{saveError}</p>}
      <ol className="list">
        {crate.tracks.map((track, i) => (
          <TrackRow key={`${displayName(track)}-${i}`} track={track} index={i}
            startsAt={slotStart(i, count, crate.durationMinutes)}
            transition={crate.flow.available ? crate.flow.transitions.find((t) => t.fromPosition === i + 1) : undefined}
            disabled={busy} replacing={activity.kind === "replacing" && activity.index === i}
            onReplace={() => onReplace(i)} onRemove={() => onRemove(i)} />
        ))}
      </ol>
      <VibeLegend />
      <p className="note">
        O Claude pesquisou na web e marcou o que conseguiu confirmar; o motor de set ordenou pela curva, pelos tons e pelo BPM.
        Ouça antes de comprar: BPM e tom podem variar entre lojas.
      </p>
    </div>
  );
}
