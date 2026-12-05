import { loginUrl, PROVIDER_NAMES } from "../api/accountApi";
import type { Account, Allowance } from "../domain/types";

interface Props {
  account: Account | null;
  crates?: Allowance;
  busy: boolean;
  status: string;
  onGenerate: () => void;
  onCancel: () => void;
}

/** Botão de gerar, ou o que falta para poder gerar: entrar ou esperar a cota renovar. */
export function GenerateControls({ account, crates, busy, status, onGenerate, onCancel }: Props) {
  if (account && !account.authenticated) {
    return (
      <div className="go">
        {account.providers.length ? (
          <>
            {account.providers.map((provider) => (
              <a key={provider} className="btn" href={loginUrl(provider)}>
                Entrar com {PROVIDER_NAMES[provider] ?? provider}
              </a>
            ))}
            <span className="status">Entre para cavar faixas. Cada conta tem uma cota diária.</span>
          </>
        ) : (
          <span className="status">O login ainda não foi configurado neste servidor (veja o README).</span>
        )}
        {status && <span className="status" aria-live="polite">{status}</span>}
      </div>
    );
  }

  const exhausted = crates?.remaining === 0;
  return (
    <div className="go">
      <button className="btn" type="button" disabled={busy || !account || exhausted} onClick={onGenerate}>
        Cavar faixas
      </button>
      {busy && <button className="ghost" type="button" onClick={onCancel}>Cancelar</button>}
      <span className="status" aria-live="polite">
        {status || (exhausted ? "Você já usou a cota de hoje. Ela renova à meia-noite." : "")}
      </span>
    </div>
  );
}
