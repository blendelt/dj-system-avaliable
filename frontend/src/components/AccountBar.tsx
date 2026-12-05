import type { Account, Allowance } from "../domain/types";

interface Props {
  account: Account | null;
  crates?: Allowance;
  onSignOut: () => void;
}

/** Canto do cabeçalho: quem está logado e quantos crates ainda dá para gerar hoje. */
export function AccountBar({ account, crates, onSignOut }: Props) {
  if (!account?.authenticated || !account.user) return null;
  const { user } = account;
  return (
    <div className="account">
      {user.avatarUrl ? (
        <img className="avatar" src={user.avatarUrl} alt="" width={36} height={36} referrerPolicy="no-referrer" />
      ) : (
        <span className="avatar" aria-hidden="true">{user.name.charAt(0).toUpperCase()}</span>
      )}
      <div className="who">
        <b>{user.name}</b>
        {crates && crates.limit !== null && <span>{crates.remaining} de {crates.limit} crates hoje</span>}
      </div>
      {account.mode === "oauth" && <button className="ghost" type="button" onClick={onSignOut}>Sair</button>}
    </div>
  );
}
