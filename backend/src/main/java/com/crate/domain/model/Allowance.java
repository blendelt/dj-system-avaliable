package com.crate.domain.model;

import java.util.Objects;

/** Quanto já foi usado hoje de um tipo de uso, e o limite ({@link UsagePolicy#UNLIMITED} = sem limite). */
public record Allowance(UsageKind kind, int used, int limit) {

    public Allowance {
        Objects.requireNonNull(kind, "kind");
        if (used < 0 || (limit < 0 && limit != UsagePolicy.UNLIMITED)) {
            throw new IllegalArgumentException("Uso e limite não podem ser negativos");
        }
    }

    public boolean unlimited() {
        return limit == UsagePolicy.UNLIMITED;
    }

    /** Quantos usos ainda cabem hoje; sem limite, {@link Integer#MAX_VALUE}. */
    public int remaining() {
        return unlimited() ? Integer.MAX_VALUE : Math.max(0, limit - used);
    }

    public boolean exhausted() {
        return remaining() == 0;
    }
}
