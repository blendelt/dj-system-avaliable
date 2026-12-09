package com.crate.domain.exception;

/** Referência com dados inválidos (vazia, longa demais, tipo desconhecido). */
public final class InvalidReferenceException extends DomainException {

    public InvalidReferenceException(String message) {
        super(message);
    }
}
