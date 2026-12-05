import type { ApiError, ProgressEvent } from "../domain/types";
import { apiHeaders } from "./http";

/** Erro devolvido pela API, com código estável para o código e mensagem para o DJ. */
export class CrateApiError extends Error {
  constructor(readonly code: string, message: string) {
    super(message);
  }
}

/**
 * POST que responde em Server-Sent Events: vários `progress`, depois `done` ou `error`.
 * (EventSource só faz GET, por isso o stream é lido à mão.)
 */
export async function postWithProgress<T>(
  url: string,
  body: unknown,
  onProgress: (event: ProgressEvent) => void,
  signal: AbortSignal,
): Promise<T> {
  const response = await fetch(url, {
    method: "POST",
    headers: apiHeaders({ "Content-Type": "application/json", Accept: "text/event-stream" }),
    body: JSON.stringify(body),
    signal,
  });
  if (!response.ok || !response.body) {
    throw new CrateApiError("HTTP_" + response.status, await describeHttpError(response));
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  for (;;) {
    const { value, done } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, "\n");
    let boundary: number;
    while ((boundary = buffer.indexOf("\n\n")) >= 0) {
      const frame = parseFrame(buffer.slice(0, boundary));
      buffer = buffer.slice(boundary + 2);
      if (!frame) continue;
      if (frame.event === "done") return frame.data as T;
      if (frame.event === "error") {
        const error = frame.data as ApiError;
        throw new CrateApiError(error.code, error.message);
      }
      if (frame.event === "progress") onProgress(frame.data as ProgressEvent);
    }
  }
  throw new CrateApiError("CONNECTION_CLOSED", "A conexão terminou sem resposta. Tente de novo.");
}

function parseFrame(raw: string): { event: string; data: unknown } | null {
  let event = "message";
  const data: string[] = [];
  for (const line of raw.split("\n")) {
    if (line.startsWith("event:")) event = line.slice(6).trim();
    else if (line.startsWith("data:")) data.push(line.slice(5).trimStart());
  }
  if (!data.length) return null;
  try {
    return { event, data: JSON.parse(data.join("\n")) };
  } catch {
    return null;
  }
}

async function describeHttpError(response: Response): Promise<string> {
  if (response.status === 400) return "O briefing tem algum valor inválido. Confira BPM, duração e curva.";
  if (response.status === 401) return "Sua sessão terminou. Entre de novo para continuar.";
  if (response.status === 403) return "A página ficou desatualizada. Recarregue e tente de novo.";
  if (response.status >= 500 || response.status === 404) return "O backend não respondeu. Ele está rodando na porta 8090?";
  return (await response.text()) || `Erro ${response.status}`;
}
