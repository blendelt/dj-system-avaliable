package com.crate.domain.exception;

/** O briefing do DJ tem valores fora das regras (BPM, duração, curva...). */
public final class InvalidBriefException extends DomainException {
    public InvalidBriefException(String message) {
        super(message);
    }
}
