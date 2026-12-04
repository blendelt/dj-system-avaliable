import { IDEAS } from "../domain/catalog";

/** Antes do primeiro crate: explica o fluxo e sugere briefings. */
export function EmptyState({ onPick }: { onPick: (idea: string) => void }) {
  return (
    <div className="empty">
      <h2>O crate aparece aqui.</h2>
      <p>
        Escreva o que a pista tem que sentir, ajuste a curva e clique em <b>Cavar faixas</b>. Sem ideia? Comece por uma destas:
      </p>
      <div className="chips">
        {IDEAS.map((idea) => (
          <button key={idea} type="button" className="chip" onClick={() => onPick(idea)}>{idea}</button>
        ))}
      </div>
    </div>
  );
}
