import type { ProgressEvent } from "./types";

/** Texto curto para a linha de status. */
export function statusText(event: ProgressEvent): string {
  switch (event.type) {
    case "searching": return "Pesquisando na web…";
    case "reading": return "Conferindo uma página…";
    case "results": return `${event.count} resultados — lendo…`;
    case "filtering": return "Filtrando resultados…";
    case "composing": return "Escrevendo a seleção…";
    case "sequencing": return "Ordenando o set pela curva e pelos tons…";
  }
}

/** Linha do diário de digging, ou null se o evento não merece uma linha. */
export function logLine(event: ProgressEvent): { verb: string; detail: string } | null {
  switch (event.type) {
    case "searching": return { verb: "Buscou", detail: `“${event.query}”` };
    case "reading": return { verb: "Abriu", detail: event.host || "uma página" };
    case "sequencing": return { verb: "Motor de set", detail: "encaixando as faixas na curva" };
    default: return null;
  }
}
