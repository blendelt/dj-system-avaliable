package com.crate.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Roda o SQL de verdade (H2 em modo PostgreSQL) com o schema do Flyway. */
class JdbcUsageLedgerAdapterTest {

    private static final UserId ANA = UserId.of("github", "1");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    private JdbcUsageLedgerAdapter ledger;

    @BeforeEach
    void freshDatabase() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Flyway.configure().dataSource(dataSource).load().migrate();
        ledger = new JdbcUsageLedgerAdapter(JdbcClient.create(dataSource));
    }

    @Test
    void countsUntilTheLimit() {
        assertThat(ledger.used(ANA, UsageKind.CRATE, TODAY)).isZero();

        assertThat(ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, 2)).isTrue();
        assertThat(ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, 2)).isTrue();
        assertThat(ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, 2)).isFalse();

        assertThat(ledger.used(ANA, UsageKind.CRATE, TODAY)).isEqualTo(2);
        assertThat(ledger.used(ANA, UsageKind.CRATE, TODAY.plusDays(1))).isZero();
        assertThat(ledger.used(ANA, UsageKind.REPLACEMENT, TODAY)).isZero();
    }

    @Test
    void releaseGivesOneBackButNeverGoesNegative() {
        ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, 1);
        ledger.release(ANA, UsageKind.CRATE, TODAY);
        ledger.release(ANA, UsageKind.CRATE, TODAY);

        assertThat(ledger.used(ANA, UsageKind.CRATE, TODAY)).isZero();
        assertThat(ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, 1)).isTrue();
    }

    @Test
    void concurrentRequestsNeverPassTheLimit() throws Exception {
        int limit = 5;
        var tasks = new ArrayList<Callable<Boolean>>();
        for (int i = 0; i < 40; i++) {
            tasks.add(() -> ledger.tryConsume(ANA, UsageKind.CRATE, TODAY, limit));
        }

        long granted;
        try (var executor = Executors.newFixedThreadPool(16)) {
            granted = executor.invokeAll(tasks).stream().filter(JdbcUsageLedgerAdapterTest::get).count();
        }

        assertThat(granted).isEqualTo(limit);
        assertThat(ledger.used(ANA, UsageKind.CRATE, TODAY)).isEqualTo(limit);
    }

    private static boolean get(Future<Boolean> future) {
        try {
            return future.get();
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
