package com.crate.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.quota.QuotaExceededException;
import com.crate.application.quota.UsageQuota;
import com.crate.domain.model.Allowance;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UsagePolicy;
import com.crate.domain.model.UserId;
import com.crate.support.InMemoryUsageLedger;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class UsageQuotaTest {

    private static final UserId ANA = UserId.of("github", "1");
    private static final UserId BIA = UserId.of("google", "2");
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private final InMemoryUsageLedger ledger = new InMemoryUsageLedger();
    private final AtomicInteger calls = new AtomicInteger();

    private UsageQuota quotaAt(String instant) {
        return new UsageQuota(ledger, new UsagePolicy(2, 5), Clock.fixed(Instant.parse(instant), SAO_PAULO));
    }

    private String work() {
        calls.incrementAndGet();
        return "ok";
    }

    @Test
    void allowsUpToTheDailyLimitThenRefusesWithoutRunningTheWork() {
        var quota = quotaAt("2026-12-04T15:00:00Z");

        quota.consume(ANA, UsageKind.CRATE, this::work);
        quota.consume(ANA, UsageKind.CRATE, this::work);

        assertThatThrownBy(() -> quota.consume(ANA, UsageKind.CRATE, this::work))
                .isInstanceOfSatisfying(QuotaExceededException.class, e -> {
                    assertThat(e.kind()).isEqualTo(UsageKind.CRATE);
                    assertThat(e.limit()).isEqualTo(2);
                });
        assertThat(calls).hasValue(2);
    }

    @Test
    void withoutLimitNeverRefusesButStillCounts() {
        var quota = new UsageQuota(ledger, UsagePolicy.unlimited(), Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), SAO_PAULO));

        for (int i = 0; i < 50; i++) {
            quota.consume(ANA, UsageKind.CRATE, this::work);
        }

        assertThat(calls).hasValue(50);
        var crates = quota.usageOf(ANA).getFirst();
        assertThat(crates.used()).isEqualTo(50);
        assertThat(crates.unlimited()).isTrue();
    }

    @Test
    void countsEachUserAndKindSeparately() {
        var quota = quotaAt("2026-12-04T15:00:00Z");
        quota.consume(ANA, UsageKind.CRATE, this::work);
        quota.consume(ANA, UsageKind.CRATE, this::work);

        quota.consume(BIA, UsageKind.CRATE, this::work);
        quota.consume(ANA, UsageKind.REPLACEMENT, this::work);

        assertThat(quota.usageOf(ANA)).containsExactly(
                new Allowance(UsageKind.CRATE, 2, 2), new Allowance(UsageKind.REPLACEMENT, 1, 5));
        assertThat(quota.usageOf(BIA).getFirst().remaining()).isEqualTo(1);
    }

    @Test
    void givesTheUseBackWhenDiscoveryFails() {
        var quota = quotaAt("2026-12-04T15:00:00Z");

        assertThatThrownBy(() -> quota.consume(ANA, UsageKind.CRATE, () -> {
            throw new DiscoveryFailedException(DiscoveryFailedException.Reason.UNAVAILABLE, "fora do ar");
        })).isInstanceOf(DiscoveryFailedException.class);

        assertThat(quota.usageOf(ANA).getFirst().used()).isZero();
    }

    @Test
    void keepsTheUseWhenTheClientGivesUpMidway() {
        var quota = quotaAt("2026-12-04T15:00:00Z");

        assertThatThrownBy(() -> quota.consume(ANA, UsageKind.CRATE, () -> {
            throw new IllegalStateException("conexão fechada");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(quota.usageOf(ANA).getFirst().used()).isEqualTo(1);
    }

    @Test
    void renewsAtMidnightInTheConfiguredZone() {
        // 02:30 UTC do dia 5 ainda é 23:30 do dia 4 em São Paulo.
        var lateNight = quotaAt("2026-12-05T02:30:00Z");
        lateNight.consume(ANA, UsageKind.CRATE, this::work);
        lateNight.consume(ANA, UsageKind.CRATE, this::work);
        assertThat(lateNight.usageOf(ANA).getFirst().exhausted()).isTrue();

        var nextMorning = quotaAt("2026-12-05T03:30:00Z");
        assertThat(nextMorning.usageOf(ANA).getFirst().used()).isZero();
        assertThat(nextMorning.consume(ANA, UsageKind.CRATE, this::work)).isEqualTo("ok");
    }

    @Test
    void zeroLimitTurnsTheFeatureOff() {
        var quota = new UsageQuota(ledger, new UsagePolicy(0, 0), Clock.system(ZoneOffset.UTC));

        assertThatThrownBy(() -> quota.consume(ANA, UsageKind.REPLACEMENT, this::work))
                .isInstanceOf(QuotaExceededException.class);
        assertThat(calls).hasValue(0);
    }
}
