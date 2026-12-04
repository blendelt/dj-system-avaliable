import { useCallback, useEffect, useState } from "react";
import { fetchAccount, logout } from "../api/accountApi";
import type { Account, Allowance, UsageKind } from "../domain/types";

/** Conta do usuário: carrega no início e recarrega depois de gastar cota ou sair. */
export function useAccount() {
  const [account, setAccount] = useState<Account | null>(null);

  const refresh = useCallback(async () => setAccount(await fetchAccount()), []);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  const signOut = useCallback(async () => {
    await logout();
    await refresh();
  }, [refresh]);

  const allowance = useCallback(
    (kind: UsageKind): Allowance | undefined => account?.usage.find((a) => a.kind === kind),
    [account],
  );

  return { account, refresh, signOut, allowance };
}
