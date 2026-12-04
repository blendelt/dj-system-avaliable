import type { Account } from "../domain/types";
import { apiHeaders } from "./http";

const VISITOR: Account = { authenticated: false, mode: "oauth", providers: [], user: null, usage: [] };

/** Sempre responde: se o backend estiver fora, trata como visitante. */
export async function fetchAccount(): Promise<Account> {
  try {
    const response = await fetch("/api/me", { headers: { Accept: "application/json" } });
    return response.ok ? ((await response.json()) as Account) : VISITOR;
  } catch {
    return VISITOR;
  }
}

export async function logout(): Promise<void> {
  await fetch("/api/logout", { method: "POST", headers: apiHeaders() });
}

/** O login OAuth2 é uma navegação de página inteira (o provedor devolve para /login/oauth2/code/...). */
export const loginUrl = (provider: string) => `/oauth2/authorization/${encodeURIComponent(provider)}`;

export const PROVIDER_NAMES: Record<string, string> = { github: "GitHub", google: "Google" };
