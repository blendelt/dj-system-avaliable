import type { ReferenceKind, ReferenceLibrary } from "../domain/references";
import { apiHeaders } from "./http";

/** Erro da biblioteca de referências, com mensagem pronta para mostrar. */
export class ReferenceApiError extends Error {}

async function call(path: string, init: RequestInit = {}): Promise<ReferenceLibrary> {
  let response: Response;
  try {
    response = await fetch(path, { ...init, headers: apiHeaders(init.body ? { "Content-Type": "application/json" } : {}) });
  } catch {
    throw new ReferenceApiError("Não consegui falar com o backend. Ele está rodando?");
  }
  if (response.ok) return (await response.json()) as ReferenceLibrary;
  if (response.status === 401) throw new ReferenceApiError("Entre na sua conta para guardar referências.");
  const problem = (await response.json().catch(() => null)) as { detail?: string } | null;
  throw new ReferenceApiError(problem?.detail ?? `Não deu certo (erro ${response.status}).`);
}

export const listReferences = () => call("/api/references");

export const saveReferences = (kind: ReferenceKind, values: string[]) =>
  call("/api/references", { method: "POST", body: JSON.stringify({ kind, values }) });

export const removeReference = (kind: ReferenceKind, value: string) =>
  call("/api/references/remove", { method: "POST", body: JSON.stringify({ kind, values: [value] }) });
