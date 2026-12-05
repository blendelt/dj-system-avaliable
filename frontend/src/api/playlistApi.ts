import type { Brief, Crate, Playlist } from "../domain/types";
import { apiHeaders } from "./http";

/** Erro da API de playlists, com mensagem pronta para mostrar. */
export class PlaylistApiError extends Error {}

export interface PlaylistChanges {
  name?: string;
  brief?: Brief;
  crate?: Crate;
}

const JSON_HEADERS = { "Content-Type": "application/json" };

async function call<T>(path: string, init: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, { ...init, headers: apiHeaders(init.body ? JSON_HEADERS : {}) });
  } catch {
    throw new PlaylistApiError("Não consegui falar com o backend. Ele está rodando?");
  }
  if (response.ok) return (response.status === 204 ? undefined : await response.json()) as T;
  if (response.status === 401) throw new PlaylistApiError("Entre na sua conta para usar as playlists.");
  if (response.status === 404) throw new PlaylistApiError("Essa playlist não existe mais.");
  const problem = (await response.json().catch(() => null)) as { detail?: string } | null;
  throw new PlaylistApiError(problem?.detail ?? `Não deu certo (erro ${response.status}).`);
}

export const listPlaylists = () => call<Playlist[]>("/api/playlists");

export const createPlaylist = (input: { name?: string; brief: Brief; crate: Crate }) =>
  call<Playlist>("/api/playlists", { method: "POST", body: JSON.stringify(input) });

export const updatePlaylist = (id: string, changes: PlaylistChanges) =>
  call<Playlist>(`/api/playlists/${encodeURIComponent(id)}`, { method: "PATCH", body: JSON.stringify(changes) });

export const deletePlaylist = (id: string) =>
  call<void>(`/api/playlists/${encodeURIComponent(id)}`, { method: "DELETE" });

/** Só o que a API aceita de um crate (sem os campos locais id/createdAt/playlistId). */
export const crateOnly = ({ title, summary, tracks, flow }: Crate): Crate => ({ title, summary, tracks, flow });
