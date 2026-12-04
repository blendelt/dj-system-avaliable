package com.crate.domain.model;

import java.util.Objects;

/**
 * Identidade estável de quem usa o Crate, no formato {@code provedor:id} (ex.: {@code github:123}).
 * Não guarda nome nem e-mail: só o necessário para contar o uso.
 */
public record UserId(String value) {

    private static final int MAX_LENGTH = 200;

    public UserId {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Identificador de usuário inválido");
        }
    }

    public static UserId of(String provider, String subject) {
        return new UserId(provider + ":" + subject);
    }
}
