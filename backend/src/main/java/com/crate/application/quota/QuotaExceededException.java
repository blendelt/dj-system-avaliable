package com.crate.application.quota;

import com.crate.domain.model.UsageKind;

/** O usuário já usou tudo o que podia hoje desse tipo. */
public final class QuotaExceededException extends RuntimeException {

    private final UsageKind kind;
    private final int limit;

    public QuotaExceededException(UsageKind kind, int limit) {
        super("Cota diária esgotada: " + kind + " (" + limit + ")");
        this.kind = kind;
        this.limit = limit;
    }

    public UsageKind kind() {
        return kind;
    }

    public int limit() {
        return limit;
    }
}
