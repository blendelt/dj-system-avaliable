package com.crate.domain.model;

/** O que se guarda na biblioteca de referências: um artista ou uma faixa ("artista – título"). */
public enum ReferenceKind {
    ARTIST(120),
    TRACK(160);

    private final int maxLength;

    ReferenceKind(int maxLength) {
        this.maxLength = maxLength;
    }

    /** Mesmo limite do campo correspondente no briefing. */
    public int maxLength() {
        return maxLength;
    }
}
