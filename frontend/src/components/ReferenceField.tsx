import { useState, type KeyboardEvent } from "react";
import { includesReference, MAX_IN_BRIEF, referenceKey, toggleReference, unsaved } from "../domain/references";

interface Props {
  id: string;
  label: string;
  hint: string;
  placeholder: string;
  /** Referências deste briefing. */
  values: string[];
  onChange: (values: string[]) => void;
  /** Biblioteca guardada (null quando não há login: aí o campo funciona só para este set). */
  saved: string[] | null;
  onSave: (values: string[]) => void;
  onForget: (value: string) => void;
}

/**
 * Campo de referências (artistas ou faixas): digitar e Enter adiciona ao set; a estrela guarda na
 * biblioteca; as salvas aparecem embaixo e entram ou saem do set com um clique, sem digitar de novo.
 */
export function ReferenceField({ id, label, hint, placeholder, values, onChange, saved, onSave, onForget }: Props) {
  const [draft, setDraft] = useState("");
  const full = values.length >= MAX_IN_BRIEF;
  const toSave = saved ? unsaved(values, saved) : [];
  const filter = referenceKey(draft);
  const shelf = saved?.filter((value) => !filter || referenceKey(value).includes(filter)) ?? [];

  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== "Enter" && event.key !== ",") return;
    event.preventDefault();
    const value = draft.trim().replace(/,$/, "").trim();
    if (value && !full && !includesReference(values, value)) onChange([...values, value]);
    setDraft("");
  };

  return (
    <div className="field">
      <label htmlFor={id}>
        {label} <span className="hint">— {hint}</span>
      </label>
      <input id={id} type="text" value={draft} placeholder={full ? `Máximo de ${MAX_IN_BRIEF} por set` : placeholder}
        disabled={full && !saved?.length} onChange={(e) => setDraft(e.target.value)} onKeyDown={onKeyDown} />

      {values.length > 0 && (
        <div className="tags">
          {values.map((value) => {
            const isSaved = saved !== null && includesReference(saved, value);
            return (
              <span className="tag" key={value}>
                {saved !== null && (
                  <button type="button" className="star" aria-pressed={isSaved} disabled={isSaved}
                    aria-label={isSaved ? `${value} já está salva` : `Salvar ${value} para outros sets`}
                    title={isSaved ? "Salva na biblioteca" : "Salvar para outros sets"}
                    onClick={() => onSave([value])}>
                    {isSaved ? "★" : "☆"}
                  </button>
                )}
                {value}
                <button type="button" aria-label={`Tirar ${value} deste set`}
                  onClick={() => onChange(values.filter((v) => v !== value))}>
                  ×
                </button>
              </span>
            );
          })}
          {toSave.length > 1 && (
            <button type="button" className="linkish" onClick={() => onSave(toSave)}>
              Salvar as {toSave.length}
            </button>
          )}
        </div>
      )}

      {saved !== null && saved.length > 0 && (
        <div className="shelf" aria-label={`${label} salvas`}>
          <span className="shelf-head">
            Salvas <span className="hint">— clique para pôr ou tirar do set{draft ? `; filtrando por “${draft.trim()}”` : ""}</span>
          </span>
          <div className="shelf-items">
            {shelf.map((value) => {
              const inSet = includesReference(values, value);
              return (
                <span className="saved-ref" key={value}>
                  <button type="button" className="chip" aria-pressed={inSet} disabled={!inSet && full}
                    onClick={() => onChange(toggleReference(values, value))}>
                    {value}
                  </button>
                  <button type="button" className="forget" aria-label={`Apagar ${value} das salvas`}
                    title="Apagar das salvas" onClick={() => onForget(value)}>
                    ×
                  </button>
                </span>
              );
            })}
            {!shelf.length && <span className="hint">Nenhuma salva com “{draft.trim()}”.</span>}
          </div>
        </div>
      )}
    </div>
  );
}
