package com.crate.domain.exception;

/** Playlist com dados inválidos (nome longo demais, sem faixas...). */
public final class InvalidPlaylistException extends DomainException {

    public InvalidPlaylistException(String message) {
        super(message);
    }
}
