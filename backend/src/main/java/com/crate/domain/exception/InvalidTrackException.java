package com.crate.domain.exception;

/** Uma faixa não tem os dados mínimos para existir no domínio. */
public final class InvalidTrackException extends DomainException {
    public InvalidTrackException(String message) {
        super(message);
    }
}
