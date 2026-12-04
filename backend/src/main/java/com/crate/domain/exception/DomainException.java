package com.crate.domain.exception;

/** Base de todas as violações de regra de negócio do domínio. */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
