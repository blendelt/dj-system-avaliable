package com.crate.domain.model;

/** Quanto cada usuário pode usar por dia. */
public record UsagePolicy(int cratesPerDay, int replacementsPerDay) {

    private static final int MAX_PER_DAY = 1000;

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

    private static void requireInRange(int value, String name) {
        if (value < 0 || value > MAX_PER_DAY) {
            throw new IllegalArgumentException(name + " deve ficar entre 0 e " + MAX_PER_DAY);
        }
    }
}
