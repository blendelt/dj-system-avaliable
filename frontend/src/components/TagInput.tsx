import { useState, type KeyboardEvent } from "react";

interface Props {
  id: string;
  label: string;
  hint: string;
  placeholder: string;
  values: string[];
  onChange: (values: string[]) => void;
}

/** Campo que vira etiquetas ao apertar Enter ou vírgula. */
export function TagInput({ id, label, hint, placeholder, values, onChange }: Props) {
  const [draft, setDraft] = useState("");

  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== "Enter" && event.key !== ",") return;
    event.preventDefault();
    const value = draft.trim().replace(/,$/, "");
    if (value && !values.includes(value)) onChange([...values, value]);
    setDraft("");
  };

  return (
    <div className="field">
      <label htmlFor={id}>
        {label} <span className="hint">— {hint}</span>
      </label>
      <input id={id} type="text" value={draft} placeholder={placeholder}
        onChange={(e) => setDraft(e.target.value)} onKeyDown={onKeyDown} />
      <div className="tags">
        {values.map((value) => (
          <span className="tag" key={value}>
            {value}
            <button type="button" aria-label={`Remover ${value}`} onClick={() => onChange(values.filter((v) => v !== value))}>
              ×
            </button>
          </span>
        ))}
      </div>
    </div>
  );
}
