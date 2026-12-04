package com.crate.application.port.out;

/** O motor de set não está acessível ou respondeu algo inválido. */
public final class SequencerUnavailableException extends RuntimeException {
    public SequencerUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
