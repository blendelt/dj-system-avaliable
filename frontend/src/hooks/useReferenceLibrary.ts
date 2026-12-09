import { useCallback, useEffect, useState } from "react";
import { listReferences, ReferenceApiError, removeReference, saveReferences } from "../api/referenceApi";
import { EMPTY_LIBRARY, type ReferenceKind, type ReferenceLibrary } from "../domain/references";

const message = (e: unknown) => (e instanceof ReferenceApiError ? e.message : "Não deu certo com as referências.");

/** Biblioteca de referências do usuário logado. Cada ação devolve a biblioteca inteira do servidor. */
export function useReferenceLibrary(enabled: boolean) {
  const [library, setLibrary] = useState<ReferenceLibrary>(EMPTY_LIBRARY);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!enabled) {
      setLibrary(EMPTY_LIBRARY);
      return;
    }
    let cancelled = false;
    listReferences()
      .then((loaded) => { if (!cancelled) { setLibrary(loaded); setError(""); } })
      .catch((e: unknown) => { if (!cancelled) setError(message(e)); });
    return () => { cancelled = true; };
  }, [enabled]);

  const run = useCallback(async (action: () => Promise<ReferenceLibrary>) => {
    try {
      setLibrary(await action());
      setError("");
    } catch (e) {
      setError(message(e));
    }
  }, []);

  const save = useCallback((kind: ReferenceKind, values: string[]) => run(() => saveReferences(kind, values)), [run]);
  const remove = useCallback((kind: ReferenceKind, value: string) => run(() => removeReference(kind, value)), [run]);

  return { library, error, save, remove };
}

export type ReferenceLibraryState = ReturnType<typeof useReferenceLibrary>;
