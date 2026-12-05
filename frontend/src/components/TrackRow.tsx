import { formatClock } from "../domain/energy";
import { TIER_LABELS } from "../domain/popularity";
import type { Track, Transition } from "../domain/types";
import { COLORS } from "../domain/colors";
import { StarRating } from "./StarRating";

interface Props {
  track: Track;
  index: number;
  startsAt: number;
  transition?: Transition;
  disabled?: boolean;
  replacing?: boolean;
  /** Sem onReplace/onRemove, a linha é só leitura (playlist salva). */
  onReplace?: () => void;
  onRemove?: () => void;
}

const QUALITY_TEXT = { smooth: "transição suave", ok: "transição ok", rough: "transição arriscada" } as const;

/** Uma linha da tracklist, com metadados, motivo, dica de mix e links de busca. */
export function TrackRow({ track, index, startsAt, transition, disabled, replacing, onReplace, onRemove }: Props) {
  const energy = Math.max(0, Math.min(10, track.energy ?? 0));
  return (
    <li className="trk">
      <div className="num">
        {String(index + 1).padStart(2, "0")}
        <small>{formatClock(startsAt)}</small>
      </div>
      <div>
        <div className="tt">
          {track.artist} <span>–</span> {track.title}{" "}
          {track.verified ? <span className="ok">verificada na web</span> : <span className="warn">não confirmada</span>}{" "}
          {track.popularity && <span className={`tag-pop pop-${track.popularity}`}>{TIER_LABELS[track.popularity].singular}</span>}{" "}
          {track.color && (
            <span className="tag-color" style={{ ["--c" as string]: COLORS[track.color].hex }} title={COLORS[track.color].mood}>
              {COLORS[track.color].label}
            </span>
          )}{" "}
          {track.stars != null && <StarRating stars={track.stars} />}
        </div>
        <div className="meta">
          {track.label && <span>{track.label}{track.releaseYear ? ` · ${track.releaseYear}` : ""}</span>}
          {track.bpm != null && <b>{track.bpm} BPM</b>}
          {track.key && <b>{track.key}</b>}
          <span>
            energia {energy}
            <span className="en"><i style={{ width: `${energy * 10}%` }} /></span>
          </span>
        </div>
        {track.rationale && <p className="why">{track.rationale}</p>}
        {transition && (
          <p className={`mix q-${transition.quality}`}>
            ↳ {QUALITY_TEXT[transition.quality]}
            {track.transitionTip ? ` — ${track.transitionTip}` : ""}
          </p>
        )}
        <SearchLinks track={track} />
      </div>
      {(onReplace || onRemove) && (
        <div className="acts">
          {onReplace && (
            <button className="ghost" type="button" disabled={disabled} onClick={onReplace}>
              {replacing ? "Buscando…" : "Trocar"}
            </button>
          )}
          {onRemove && <button className="ghost" type="button" disabled={disabled} onClick={onRemove}>Tirar</button>}
        </div>
      )}
    </li>
  );
}

function SearchLinks({ track }: { track: Track }) {
  const q = encodeURIComponent(`${track.artist} ${track.title}`);
  const stores: Array<[string, string]> = [
    ["Beatport", `https://www.beatport.com/search?q=${q}`],
    ["Spotify", `https://open.spotify.com/search/${q}`],
    ["YouTube", `https://www.youtube.com/results?search_query=${q}`],
    ["Bandcamp", `https://bandcamp.com/search?q=${q}`],
    ["Discogs", `https://www.discogs.com/search/?q=${q}&type=all`],
  ];
  const source = track.source && /^https:\/\//i.test(track.source) ? track.source : null;
  return (
    <div className="links">
      {source && (
        <a href={source} target="_blank" rel="noopener noreferrer"><b>Fonte: {hostOf(source)}</b></a>
      )}
      {stores.map(([name, url]) => (
        <a key={name} href={url} target="_blank" rel="noopener noreferrer">{name}</a>
      ))}
    </div>
  );
}

function hostOf(url: string): string {
  try {
    return new URL(url).hostname.replace(/^www\./, "");
  } catch {
    return "link";
  }
}
