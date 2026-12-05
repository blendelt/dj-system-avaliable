import { STAR_MEANING } from "../domain/colors";

/** 1–4 estrelas: as cheias em dourado, as vazias apagadas, para ler de relance. */
export function StarRating({ stars, withTitle = true }: { stars: number; withTitle?: boolean }) {
  return (
    <span className="stars" role="img" aria-label={`${stars} de 4 estrelas`}
      title={withTitle ? `${stars} de 4: ${STAR_MEANING[stars] ?? ""}` : undefined}>
      {"★".repeat(stars)}<span className="off">{"★".repeat(4 - stars)}</span>
    </span>
  );
}
