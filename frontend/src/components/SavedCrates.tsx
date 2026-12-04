import type { StoredCrate } from "../domain/types";

interface Props {
  crates: StoredCrate[];
  onOpen: (crate: StoredCrate) => void;
  onDelete: (id: number) => void;
}

/** Crates guardados neste navegador. */
export function SavedCrates({ crates, onOpen, onDelete }: Props) {
  if (!crates.length) return null;
  return (
    <details className="saved-box">
      <summary>Crates salvos ({crates.length})</summary>
      <div className="saved">
        {crates.map((crate) => (
          <div key={crate.id}>
            <span>
              <b>{crate.title}</b> · {crate.tracks.length} faixas · {new Date(crate.createdAt).toLocaleDateString("pt-BR")}
            </span>
            <button className="ghost" type="button" onClick={() => onOpen(crate)}>Abrir</button>
            <button className="ghost" type="button" onClick={() => onDelete(crate.id)}>Apagar</button>
          </div>
        ))}
      </div>
    </details>
  );
}
