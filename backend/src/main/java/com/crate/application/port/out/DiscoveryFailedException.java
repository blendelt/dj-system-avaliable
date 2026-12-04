package com.crate.application.port.out;

/** A descoberta de faixas falhou; {@link Reason} diz por quê, sem vazar detalhes do provedor. */
public final class DiscoveryFailedException extends RuntimeException {

    public enum Reason {
        NOT_CONFIGURED,
        UNAUTHORIZED,
        RATE_LIMITED,
        REFUSED,
        INVALID_RESPONSE,
        UNAVAILABLE
    }

    private final Reason reason;

    public DiscoveryFailedException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public DiscoveryFailedException(Reason reason, String message) {
        this(reason, message, null);
    }

    public Reason reason() {
        return reason;
    }
}
