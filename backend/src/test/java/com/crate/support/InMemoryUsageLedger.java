package com.crate.support;

import com.crate.application.port.out.UsageLedgerPort;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** Contador em memória para testes de aplicação. */
public final class InMemoryUsageLedger implements UsageLedgerPort {

    private record Key(UserId user, UsageKind kind, LocalDate day) {
    }

    private final Map<Key, Integer> counts = new HashMap<>();

    @Override
    public synchronized boolean tryConsume(UserId user, UsageKind kind, LocalDate day, int limit) {
        var key = new Key(user, kind, day);
        int used = counts.getOrDefault(key, 0);
        if (used >= limit) {
            return false;
        }
        counts.put(key, used + 1);
        return true;
    }

    @Override
    public synchronized void release(UserId user, UsageKind kind, LocalDate day) {
        counts.computeIfPresent(new Key(user, kind, day), (k, used) -> Math.max(0, used - 1));
    }

    @Override
    public synchronized int used(UserId user, UsageKind kind, LocalDate day) {
        return counts.getOrDefault(new Key(user, kind, day), 0);
    }
}
