import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { crateOnly } from "./api/playlistApi";
import { AccountBar } from "./components/AccountBar";
import { BriefingPanel } from "./components/BriefingPanel";
import { CratePanel } from "./components/CratePanel";
import { DiggingLog } from "./components/DiggingLog";
import { EmptyState } from "./components/EmptyState";
import { EnergyCurvePanel } from "./components/EnergyCurvePanel";
import { PlaylistsView } from "./components/PlaylistsView";
import { DEFAULT_BRIEF } from "./domain/catalog";
import { normalizeBrief } from "./domain/popularity";
import type { Brief, Playlist, StoredCrate } from "./domain/types";
import { useAccount } from "./hooks/useAccount";
import { useCrateSession } from "./hooks/useCrateSession";
import { useLocalStorage } from "./hooks/useLocalStorage";
import { usePlaylists } from "./hooks/usePlaylists";
import { useReferenceLibrary } from "./hooks/useReferenceLibrary";

type View = "create" | "playlists";

const viewFromHash = (): View => (window.location.hash === "#playlists" ? "playlists" : "create");

export function App() {
  const [storedBrief, setBrief] = useLocalStorage<Brief>("crate.brief", DEFAULT_BRIEF);
  const brief = useMemo(() => normalizeBrief(storedBrief), [storedBrief]);
  /** Crates salvos só no navegador, de antes das playlists no servidor: dá para importar. */
  const [legacy, setLegacy] = useLocalStorage<StoredCrate[]>("crate.saved", []);
  const { account, refresh, signOut, allowance } = useAccount();
  const session = useCrateSession(brief, refresh);
  const signedIn = account?.authenticated ?? false;
  const lists = usePlaylists(signedIn);
  const references = useReferenceLibrary(signedIn);
  const [view, setView] = useState<View>(viewFromHash);
  const [lastSaved, setLastSaved] = useState<StoredCrate | null>(null);
  const [loginFailed] = useState(() => new URLSearchParams(window.location.search).has("login"));
  const output = useRef<HTMLDivElement>(null);
  const generating = session.activity.kind === "generating";
  const crate = session.crate;

  useEffect(() => {
    if (loginFailed) window.history.replaceState(null, "", window.location.pathname);
  }, [loginFailed]);

  useEffect(() => {
    if (generating) output.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  }, [generating]);

  useEffect(() => {
    const onHash = () => setView(viewFromHash());
    window.addEventListener("hashchange", onHash);
    return () => window.removeEventListener("hashchange", onHash);
  }, []);

  // ao abrir a aba, busca de novo: pega o que foi salvo em outra janela
  const reloadPlaylists = lists.reload;
  useEffect(() => {
    if (view === "playlists" && signedIn) void reloadPlaylists();
  }, [view, signedIn, reloadPlaylists]);

  const goTo = useCallback((next: View) => {
    window.location.hash = next === "playlists" ? "playlists" : "";
    setView(next);
    window.scrollTo({ top: 0 });
  }, []);

  /** Salva o crate aberto: atualiza a playlist de onde ele veio ou cria uma nova. */
  const saveCrate = useCallback(async () => {
    if (!crate) return;
    const crateBrief = { ...brief, durationMinutes: crate.durationMinutes };
    const stillExists = crate.playlistId && lists.playlists.some((p) => p.id === crate.playlistId);
    const playlist = stillExists
      ? await lists.update(crate.playlistId!, { brief: crateBrief, crate: crateOnly(crate) })
      : await lists.create({ brief: crateBrief, crate: crateOnly(crate) });
    const linked = { ...crate, playlistId: playlist.id };
    session.setCrate(linked);
    setLastSaved(linked);
  }, [brief, crate, lists, session]);

  /** Leva a playlist para o editor (aba Criar), com o briefing dela, para trocar faixas e salvar de novo. */
  const openPlaylist = useCallback((playlist: Playlist) => {
    const opened: StoredCrate = {
      ...playlist.crate, id: Date.now(), createdAt: playlist.createdAt,
      durationMinutes: playlist.brief.durationMinutes, playlistId: playlist.id,
    };
    setBrief(normalizeBrief(playlist.brief));
    session.setCrate(opened);
    setLastSaved(opened);
    goTo("create");
  }, [goTo, session, setBrief]);

  const deletePlaylist = useCallback(async (id: string) => {
    await lists.remove(id);
    if (crate?.playlistId === id) session.setCrate({ ...crate, playlistId: undefined });
  }, [crate, lists, session]);

  const importLegacy = useCallback(async () => {
    let remaining = [...legacy];
    // do mais antigo para o mais novo, para a lista ficar na mesma ordem de antes
    for (const old of [...legacy].reverse()) {
      await lists.create({ name: old.title, brief: { ...brief, durationMinutes: old.durationMinutes }, crate: crateOnly(old) });
      remaining = remaining.filter((c) => c.id !== old.id);
      setLegacy(remaining);
    }
  }, [brief, legacy, lists, setLegacy]);

  return (
    <>
      <header className="band head">
        <div className="wrap">
          <div className="topline">
            <h1>Crate<b>.</b></h1>
            <AccountBar account={account} crates={allowance("crate")} onSignOut={() => void signOut()} />
          </div>
          <p className="lede">
            Descreva a sensação, desenhe a energia do set, dê referências: o Claude pesquisa faixas na web e o motor de set
            coloca tudo na ordem certa.
          </p>
          <nav className="tabs" aria-label="Seções">
            <button type="button" className="tab" aria-current={view === "create" ? "page" : undefined}
              onClick={() => goTo("create")}>Criar set</button>
            <button type="button" className="tab" aria-current={view === "playlists" ? "page" : undefined}
              onClick={() => goTo("playlists")}>
              Playlists{signedIn && lists.playlists.length > 0 && <span className="count">{lists.playlists.length}</span>}
            </button>
          </nav>
        </div>
      </header>

      {view === "playlists" ? (
        <section className="band tight">
          <div className="wrap">
            <PlaylistsView signedIn={signedIn} playlists={lists.playlists} state={lists.state} error={lists.error}
              openId={crate?.playlistId ?? null} legacyCount={signedIn ? legacy.length : 0}
              onRetry={() => void lists.reload()} onOpen={openPlaylist}
              onRename={async (id, name) => { await lists.update(id, { name }); }}
              onDelete={deletePlaylist} onImport={importLegacy} onGoCreate={() => goTo("create")} />
          </div>
        </section>
      ) : (
        <>
          <section className="band tight">
            <div className="wrap grid">
              <BriefingPanel brief={brief} onChange={setBrief} references={signedIn ? references : null} />
              <EnergyCurvePanel brief={brief} tracks={crate?.tracks ?? []} account={account}
                crates={allowance("crate")} busy={session.activity.kind !== "idle"}
                status={session.status || (loginFailed ? "Não deu para entrar. Tente de novo." : "")} onChange={setBrief}
                onGenerate={session.generate} onCancel={session.cancel} />
            </div>
          </section>

          <section className="band tight">
            <div className="wrap" ref={output}>
              {generating ? (
                <DiggingLog lines={session.log} />
              ) : crate ? (
                <CratePanel crate={crate} activity={session.activity} onReplace={session.replace}
                  onRemove={session.remove} onSave={saveCrate}
                  linked={Boolean(crate.playlistId)} saved={crate === lastSaved} />
              ) : (
                <EmptyState onPick={(mood) => setBrief({ ...brief, mood })} />
              )}
            </div>
          </section>
        </>
      )}
    </>
  );
}
