import { useCallback, useRef, useState } from "react";
import { displayName, generateCrate, replaceTrack, scoreFlow } from "../api/crateApi";
import { CrateApiError } from "../api/sse";
import { energyAt } from "../domain/energy";
import { logLine, statusText } from "../domain/progress";
import type { Brief, ProgressEvent, StoredCrate } from "../domain/types";
import { useLocalStorage } from "./useLocalStorage";

export type Activity = { kind: "idle" } | { kind: "generating" } | { kind: "replacing"; index: number };
export interface LogLine { verb: string; detail: string }

/**
 * Estado e ações do crate atual: gerar, trocar, tirar, cancelar.
 * {@code onUsage} é chamado depois de cada pedido ao Claude, para a tela atualizar a cota.
 */
export function useCrateSession(brief: Brief, onUsage: () => void = () => {}) {
  const [crate, setCrate] = useLocalStorage<StoredCrate | null>("crate.current", null);
  const [activity, setActivity] = useState<Activity>({ kind: "idle" });
  const [status, setStatus] = useState("");
  const [log, setLog] = useState<LogLine[]>([]);
  const controller = useRef<AbortController | null>(null);

  const onProgress = useCallback((event: ProgressEvent) => {
    setStatus(statusText(event));
    const line = logLine(event);
    if (line) setLog((prev) => [...prev, line]);
  }, []);

  const fail = (error: unknown) => {
    if (error instanceof DOMException && error.name === "AbortError") setStatus("Cancelado.");
    else if (error instanceof CrateApiError) setStatus(error.message);
    else setStatus("Não consegui falar com o backend. Ele está rodando?");
  };

  const generate = useCallback(async () => {
    controller.current = new AbortController();
    setActivity({ kind: "generating" });
    setLog([]);
    setStatus("Abrindo as caixas de discos…");
    try {
      const result = await generateCrate(brief, onProgress, controller.current.signal);
      setCrate({ ...result, id: Date.now(), createdAt: Date.now(), durationMinutes: brief.durationMinutes });
      setStatus(`${result.tracks.length} faixas no crate.`);
    } catch (error) {
      fail(error);
    } finally {
      setActivity({ kind: "idle" });
      onUsage();
    }
  }, [brief, onProgress, onUsage, setCrate]);

  /** O briefing do crate atual usa a duração com que ele foi gerado. */
  const crateBrief = useCallback(
    (current: StoredCrate): Brief => ({ ...brief, durationMinutes: current.durationMinutes }),
    [brief],
  );

  const refreshFlow = useCallback(
    async (current: StoredCrate) => {
      const flow = await scoreFlow(crateBrief(current), current.tracks);
      setCrate((prev) => (prev && prev.id === current.id ? { ...prev, flow } : prev));
    },
    [crateBrief, setCrate],
  );

  const replace = useCallback(
    async (index: number) => {
      if (!crate) return;
      const tracks = crate.tracks;
      const current = tracks[index];
      if (!current) return;
      controller.current = new AbortController();
      setActivity({ kind: "replacing", index });
      setStatus(`Procurando outra faixa para o slot ${index + 1}…`);
      try {
        const track = await replaceTrack(
          {
            brief: crateBrief(crate),
            targetEnergy: current.energy ?? energyAt(brief.curve, (index + 0.5) / tracks.length),
            previous: tracks[index - 1] ?? null,
            next: tracks[index + 1] ?? null,
            exclusions: tracks.map(displayName),
            popularity: current.popularity ?? null,
            stars: current.stars ?? null,
            color: current.color ?? null,
          },
          (event) => setStatus(event.type === "searching" ? `Slot ${index + 1}: buscou “${event.query}”` : statusText(event)),
          controller.current.signal,
        );
        const updated = { ...crate, tracks: tracks.map((t, i) => (i === index ? track : t)) };
        setCrate(updated);
        setStatus(`Slot ${index + 1} trocado.`);
        void refreshFlow(updated);
      } catch (error) {
        fail(error);
      } finally {
        setActivity({ kind: "idle" });
        onUsage();
      }
    },
    [brief.curve, crate, crateBrief, onUsage, refreshFlow, setCrate],
  );

  const remove = useCallback(
    (index: number) => {
      if (!crate) return;
      const tracks = crate.tracks.filter((_, i) => i !== index);
      if (!tracks.length) {
        setCrate(null);
        return;
      }
      const updated = { ...crate, tracks };
      setCrate(updated);
      void refreshFlow(updated);
    },
    [crate, refreshFlow, setCrate],
  );

  const cancel = useCallback(() => controller.current?.abort(), []);

  return { crate, setCrate, activity, status, log, generate, replace, remove, cancel };
}
