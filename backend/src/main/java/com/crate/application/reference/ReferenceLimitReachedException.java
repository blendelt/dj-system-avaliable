package com.crate.application.reference;

/** O usuário já guardou o máximo de referências. */
public final class ReferenceLimitReachedException extends RuntimeException {

    private final int limit;

    public ReferenceLimitReachedException(int limit) {
        super("Limite de " + limit + " referências atingido");
        this.limit = limit;
    }

    public int limit() {
        return limit;
    }
}
