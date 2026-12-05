package com.crate.application.playlist;

/** O usuário já guardou o máximo de playlists. */
public final class PlaylistLimitReachedException extends RuntimeException {

    private final int limit;

    public PlaylistLimitReachedException(int limit) {
        super("Limite de " + limit + " playlists atingido");
        this.limit = limit;
    }

    public int limit() {
        return limit;
    }
}
