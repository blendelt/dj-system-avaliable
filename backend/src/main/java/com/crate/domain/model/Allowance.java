package com.crate.domain.model;

import java.util.Objects;

/** Quanto já foi usado hoje de um tipo de uso, e o limite. */
public record Allowance(UsageKind kind, int used, int limit) {

    public Allowance {
        Objects.requireNonNull(kind, "kind");
        if (used < 0 || limit < 0) {
            throw new IllegalArgumentException("Uso e limite não podem ser negativos");
        }
    }

    public int remaining() {
        return Math.max(0, limit - used);
    }

    public boolean exhausted() {
        return remaining() == 0;
    }
}
