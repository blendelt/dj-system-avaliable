package com.crate.application.playlist;

/** A playlist não existe ou é de outra pessoa (as duas respostas são iguais de propósito). */
public final class PlaylistNotFoundException extends RuntimeException {

    public PlaylistNotFoundException() {
        super("Playlist não encontrada");
    }
}
