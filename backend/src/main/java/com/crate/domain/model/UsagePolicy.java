package com.crate.domain.model;

/** Quanto cada usuário pode usar por dia. {@link #UNLIMITED} (-1) = sem limite; 0 = recurso desligado. */
public record UsagePolicy(int cratesPerDay, int replacementsPerDay) {

    public static final int UNLIMITED = -1;
    private static final int MAX_PER_DAY = 1000;

    /** Sem limite nenhum (modo local: um usuário só, na própria conta). */
    public static UsagePolicy unlimited() {
        return new UsagePolicy(UNLIMITED, UNLIMITED);
    }

    public UsagePolicy {
        requireInRange(cratesPerDay, "cratesPerDay");
        requireInRange(replacementsPerDay, "replacementsPerDay");
    }

    public int limitFor(UsageKind kind) {
        return switch (kind) {
            case CRATE -> cratesPerDay;
            case REPLACEMENT -> replacementsPerDay;
        };
    }

    public boolean isUnlimited(UsageKind kind) {
        return limitFor(kind) == UNLIMITED;
    }

    private static void requireInRange(int value, String name) {
        if (value != UNLIMITED && (value < 0 || value > MAX_PER_DAY)) {
            throw new IllegalArgumentException(name + " deve ser -1 (sem limite) ou ficar entre 0 e " + MAX_PER_DAY);
        }
    }
}
