package com.crate.domain.model;

/** O que consome cota: cada um chama o Claude com busca na web. */
public enum UsageKind {
    /** Um crate completo. */
    CRATE,
    /** A troca de uma faixa. */
    REPLACEMENT
}
