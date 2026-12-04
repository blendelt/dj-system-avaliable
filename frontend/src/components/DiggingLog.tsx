import type { LogLine } from "../hooks/useCrateSession";

/** O que o Claude está fazendo agora, linha a linha. */
export function DiggingLog({ lines }: { lines: LogLine[] }) {
  return (
    <div className="digging">
      <h2>Cavando faixas<span className="dots" /></h2>
      <p>O Claude está pesquisando lojas, selos e tracklists e conferindo se cada faixa existe. Costuma levar de 1 a 3 minutos.</p>
      <ol className="log">
        {lines.map((line, i) => (
          <li key={i}><span>{line.verb}</span> {line.detail}</li>
        ))}
      </ol>
    </div>
  );
}
