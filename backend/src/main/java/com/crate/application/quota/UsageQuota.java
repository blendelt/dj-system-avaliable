package com.crate.application.quota;

import com.crate.application.port.in.GetUsageUseCase;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.UsageLedgerPort;
import com.crate.domain.model.Allowance;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UsagePolicy;
import com.crate.domain.model.UserId;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Cota diária por usuário. Reserva um uso antes do trabalho e devolve se a descoberta falhar
 * (erro do provedor não é culpa do usuário). O dia vira à meia-noite no fuso do relógio.
 */
public final class UsageQuota implements GetUsageUseCase {

    private final UsageLedgerPort ledger;
    private final UsagePolicy policy;
    private final Clock clock;

    public UsageQuota(UsageLedgerPort ledger, UsagePolicy policy, Clock clock) {
        this.ledger = Objects.requireNonNull(ledger);
        this.policy = Objects.requireNonNull(policy);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Roda {@code work} gastando 1 uso de {@code kind}; sem cota, nem começa. */
    public <T> T consume(UserId user, UsageKind kind, Supplier<T> work) {
        var day = today();
        int limit = policy.limitFor(kind);
        // sem limite, o uso continua sendo contado (para mostrar quanto foi usado), só nunca barra
        int effective = policy.isUnlimited(kind) ? Integer.MAX_VALUE : limit;
        if (!ledger.tryConsume(user, kind, day, effective)) {
            throw new QuotaExceededException(kind, limit);
        }
        try {
            return work.get();
        } catch (DiscoveryFailedException e) {
            ledger.release(user, kind, day);
            throw e;
        }
    }

    @Override
    public List<Allowance> usageOf(UserId user) {
        var day = today();
        return Arrays.stream(UsageKind.values())
                .map(kind -> new Allowance(kind, ledger.used(user, kind, day), policy.limitFor(kind)))
                .toList();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
