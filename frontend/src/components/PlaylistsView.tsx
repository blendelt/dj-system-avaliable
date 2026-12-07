import { useEffect, useMemo, useState } from "react";
import { slotStart } from "../domain/energy";
import { matchesQuery, tracklistText } from "../domain/tracklist";
import type { Playlist } from "../domain/types";
import type { LoadState } from "../hooks/usePlaylists";
import { TrackRow } from "./TrackRow";
import { VibeLegend } from "./VibeLegend";

interface Props {
  signedIn: boolean;
  playlists: Playlist[];
  state: LoadState;
  error: string;
  /** Playlist aberta agora no editor (aba Criar), se houver. */
  openId: string | null;
  legacyCount: number;
  onRetry: () => void;
  onOpen: (playlist: Playlist) => void;
  onRename: (id: string, name: string) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
  onImport: () => Promise<void>;
  onGoCreate: () => void;
}

const date = (ms: number) => new Date(ms).toLocaleDateString("pt-BR", { day: "2-digit", month: "short", year: "numeric" });

/** Aba Playlists: lista com busca à esquerda, detalhes da escolhida à direita. */
export function PlaylistsView(props: Props) {
  const { signedIn, playlists, state, error, openId, legacyCount, onRetry, onGoCreate, onDelete } = props;
  const [query, setQuery] = useState("");
  const [selectedId, setSelectedId] = useState<string | null>(null);
  /** Playlist da lista esperando confirmação para apagar. */
  const [confirmId, setConfirmId] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState("");

  const remove = async (id: string) => {
    setDeleting(true);
    setDeleteError("");
    try {
      await onDelete(id);
      setConfirmId(null);
    } catch (e) {
      setDeleteError(e instanceof Error ? e.message : "Não deu para apagar.");
    } finally {
      setDeleting(false);
    }
  };

  const visible = useMemo(
    () => playlists.filter((p) => matchesQuery(query, [p.name, p.crate.title, p.brief.mood, ...p.brief.genres,
      ...p.crate.tracks.flatMap((t) => [t.artist, t.title])])),
    [playlists, query],
  );
  const selected = visible.find((p) => p.id === selectedId) ?? visible[0] ?? null;

  if (!signedIn) {
    return <div className="empty">Entre na sua conta para guardar e ver suas playlists.</div>;
  }
  if (state === "loading" && !playlists.length) {
    return <div className="empty">Carregando suas playlists…</div>;
  }
  if (state === "error") {
    return (
      <div className="empty" role="alert">
        {error} <button className="ghost" type="button" onClick={onRetry}>Tentar de novo</button>
      </div>
    );
  }

  return (
    <div>
      {legacyCount > 0 && <LegacyImport count={legacyCount} onImport={props.onImport} />}
      {!playlists.length ? (
        <div className="empty">
          <p>Nenhuma playlist ainda. Gere um crate e use <b>Salvar playlist</b> para guardá-lo aqui.</p>
          <button className="btn" type="button" onClick={onGoCreate}>Criar um set</button>
        </div>
      ) : (
        <div className="pl-grid">
          <aside className="pl-side">
            <input type="search" placeholder="Buscar por nome, vertente, artista…" aria-label="Buscar playlists"
              value={query} onChange={(e) => setQuery(e.target.value)} />
            <p className="hint">
              {visible.length === playlists.length ? `${playlists.length} playlists` : `${visible.length} de ${playlists.length}`}
            </p>
            <ul className="pl-list">
              {visible.map((p) => (
                <li key={p.id} className="pl-row">
                  <button type="button" className="pl-item" aria-current={selected?.id === p.id}
                    onClick={() => setSelectedId(p.id)}>
                    <b>{p.name}</b>
                    <span>
                      {p.crate.tracks.length} faixas · {p.brief.durationMinutes} min
                      {p.crate.flow.available ? ` · fluidez ${p.crate.flow.score}` : ""}
                    </span>
                    <span>{p.brief.genres.slice(0, 3).join(", ") || "sem vertente"} · {date(p.updatedAt)}</span>
                    {openId === p.id && <span className="pl-open">aberta no editor</span>}
                  </button>
                  {confirmId === p.id ? (
                    <div className="pl-confirm pl-row-confirm" role="alert">
                      <span>Apagar “{p.name}”? Não dá para desfazer.</span>
                      <button className="ghost danger" type="button" disabled={deleting}
                        onClick={() => void remove(p.id)}>{deleting ? "Apagando…" : "Apagar"}</button>
                      <button className="ghost" type="button" disabled={deleting}
                        onClick={() => { setConfirmId(null); setDeleteError(""); }}>Manter</button>
                      {deleteError && <span className="status">{deleteError}</span>}
                    </div>
                  ) : (
                    <button type="button" className="pl-del" aria-label={`Apagar a playlist ${p.name}`} title="Apagar playlist"
                      onClick={() => { setConfirmId(p.id); setDeleteError(""); }}>
                      <TrashIcon />
                    </button>
                  )}
                </li>
              ))}
              {!visible.length && <li className="hint">Nada encontrado para “{query}”.</li>}
            </ul>
          </aside>
          {selected && <PlaylistDetail key={selected.id} playlist={selected} {...props} />}
        </div>
      )}
    </div>
  );
}

function PlaylistDetail({ playlist, onOpen, onRename, onDelete }: Props & { playlist: Playlist }) {
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(playlist.name);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const { crate, brief } = playlist;

  useEffect(() => setName(playlist.name), [playlist.name]);

  const run = async (action: () => Promise<void>, done?: string) => {
    setBusy(true);
    setMessage("");
    try {
      await action();
      if (done) setMessage(done);
    } catch (e) {
      setMessage(e instanceof Error ? e.message : "Não deu certo.");
    } finally {
      setBusy(false);
    }
  };

  const copy = () => run(async () => {
    await navigator.clipboard.writeText(tracklistText(playlist.name, crate.tracks));
  }, "Tracklist copiada.");

  const saveName = () => run(async () => {
    await onRename(playlist.id, name);
    setEditing(false);
  });

  return (
    <section className="pl-detail" aria-label={`Playlist ${playlist.name}`}>
      <div className="crate-head">
        <div>
          {editing ? (
            <form className="pl-rename" onSubmit={(e) => { e.preventDefault(); void saveName(); }}>
              <input aria-label="Nome da playlist" value={name} maxLength={120} autoFocus
                onChange={(e) => setName(e.target.value)} />
              <button className="ghost" type="submit" disabled={busy}>Salvar</button>
              <button className="ghost" type="button" onClick={() => { setEditing(false); setName(playlist.name); }}>
                Cancelar
              </button>
            </form>
          ) : (
            <h2>{playlist.name}</h2>
          )}
          {crate.summary && <p>{crate.summary}</p>}
        </div>
        {crate.flow.available && (
          <div className="flow" title="Fluidez calculada pelo motor de set quando a playlist foi salva">
            <b>{crate.flow.score}</b><span>fluidez</span>
          </div>
        )}
      </div>

      <div className="pl-actions">
        <button className="btn" type="button" onClick={() => onOpen(playlist)}>Abrir no editor</button>
        <button className="ghost" type="button" onClick={() => void copy()}>Copiar tracklist</button>
        {!editing && <button className="ghost" type="button" onClick={() => setEditing(true)}>Renomear</button>}
        {confirmDelete ? (
          <span className="pl-confirm" role="alert">
            Apagar “{playlist.name}”? Não dá para desfazer.
            <button className="ghost danger" type="button" disabled={busy}
              onClick={() => void run(() => onDelete(playlist.id))}>Apagar</button>
            <button className="ghost" type="button" onClick={() => setConfirmDelete(false)}>Manter</button>
          </span>
        ) : (
          <button className="ghost" type="button" onClick={() => setConfirmDelete(true)}>Apagar</button>
        )}
      </div>
      {message && <p className="status" role="status">{message}</p>}

      <dl className="pl-brief">
        {brief.mood && <div><dt>Sensação</dt><dd>“{brief.mood}”</dd></div>}
        <div><dt>Vertentes</dt><dd>{brief.genres.join(", ") || "—"}</dd></div>
        <div><dt>Set</dt><dd>{brief.durationMinutes} min · {brief.bpmMin}–{brief.bpmMax} BPM · {crate.tracks.length} faixas</dd></div>
        <div><dt>Salva em</dt><dd>{date(playlist.createdAt)}{playlist.updatedAt !== playlist.createdAt ? ` · alterada em ${date(playlist.updatedAt)}` : ""}</dd></div>
      </dl>


      <ol className="list">
        {crate.tracks.map((track, i) => (
          <TrackRow key={`${track.artist}-${track.title}-${i}`} track={track} index={i}
            startsAt={slotStart(i, crate.tracks.length, brief.durationMinutes)}
            transition={crate.flow.available ? crate.flow.transitions.find((t) => t.fromPosition === i + 1) : undefined} />
        ))}
      </ol>
      <VibeLegend />
    </section>
  );
}

function TrashIcon() {
  return (
    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v6M14 11v6" />
    </svg>
  );
}

function LegacyImport({ count, onImport }: { count: number; onImport: () => Promise<void> }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  return (
    <div className="pl-legacy">
      <span>
        {count === 1 ? "Há 1 crate salvo" : `Há ${count} crates salvos`} só neste navegador, de antes das playlists.
      </span>
      <button className="ghost" type="button" disabled={busy} onClick={async () => {
        setBusy(true);
        setError("");
        try {
          await onImport();
        } catch (e) {
          setError(e instanceof Error ? e.message : "Não deu para importar.");
        } finally {
          setBusy(false);
        }
      }}>
        {busy ? "Importando…" : "Importar para minhas playlists"}
      </button>
      {error && <span className="status">{error}</span>}
    </div>
  );
}
