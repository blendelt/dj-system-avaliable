package com.crate.domain.model;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Identificador de uma playlist salva. */
public record PlaylistId(UUID value) {

    public PlaylistId {
        Objects.requireNonNull(value, "value");
    }

    public static PlaylistId random() {
        return new PlaylistId(UUID.randomUUID());
    }

    /** Texto que não é um UUID vira ausente (a API responde 404, não 500). */
    public static Optional<PlaylistId> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new PlaylistId(UUID.fromString(raw.strip())));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
