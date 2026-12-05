import { useCallback, useEffect, useState } from "react";
import {
  createPlaylist, deletePlaylist, listPlaylists, PlaylistApiError, updatePlaylist, type PlaylistChanges,
} from "../api/playlistApi";
import type { Brief, Crate, Playlist } from "../domain/types";

export type LoadState = "idle" | "loading" | "ready" | "error";

/** Playlists do usuário logado. Carrega ao entrar e mantém a lista em dia depois de cada ação. */
export function usePlaylists(enabled: boolean) {
  const [playlists, setPlaylists] = useState<Playlist[]>([]);
  const [state, setState] = useState<LoadState>("idle");
  const [error, setError] = useState("");

  const reload = useCallback(async () => {
    setState("loading");
    try {
      setPlaylists(await listPlaylists());
      setError("");
      setState("ready");
    } catch (e) {
      setError(e instanceof PlaylistApiError ? e.message : "Não consegui carregar as playlists.");
      setState("error");
    }
  }, []);

  useEffect(() => {
    if (enabled) void reload();
    else {
      setPlaylists([]);
      setState("idle");
    }
  }, [enabled, reload]);

  const create = useCallback(async (input: { name?: string; brief: Brief; crate: Crate }) => {
    const created = await createPlaylist(input);
    setPlaylists((prev) => [created, ...prev]);
    return created;
  }, []);

  const update = useCallback(async (id: string, changes: PlaylistChanges) => {
    const updated = await updatePlaylist(id, changes);
    setPlaylists((prev) => [updated, ...prev.filter((p) => p.id !== id)]);
    return updated;
  }, []);

  const remove = useCallback(async (id: string) => {
    await deletePlaylist(id);
    setPlaylists((prev) => prev.filter((p) => p.id !== id));
  }, []);

  return { playlists, state, error, reload, create, update, remove };
}
