import { COLOR_ORDER, COLORS, STAR_MEANING } from "../domain/colors";
import { StarRating } from "./StarRating";

/** Legenda do código de estrelas (energia e momento) e cores (atmosfera). */
export function VibeLegend() {
  return (
    <details className="legend">
      <summary>Legenda: estrelas e cores</summary>
      <div className="legend-grid">
        <ul>
          {[1, 2, 3, 4].map((n) => (
            <li key={n}><StarRating stars={n} withTitle={false} /> {STAR_MEANING[n]}</li>
          ))}
        </ul>
        <ul>
          {COLOR_ORDER.map((color) => (
            <li key={color}>
              <span className="tag-color" style={{ ["--c" as string]: COLORS[color].hex }}>{COLORS[color].label}</span>{" "}
              {COLORS[color].mood}
            </li>
          ))}
        </ul>
      </div>
      <p className="hint">O BPM ajuda, mas o que manda é a sensação de aceleração e groove.</p>
    </details>
  );
}
