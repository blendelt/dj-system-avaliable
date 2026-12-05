package com.crate.adapter.out.persistence;

import com.crate.application.port.out.UsageLedgerPort;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Contador de uso em SQL. O incremento é um único {@code UPDATE ... WHERE used < limite},
 * então dois pedidos ao mesmo tempo nunca passam do limite. SQL portável (H2, PostgreSQL).
 */
public final class JdbcUsageLedgerAdapter implements UsageLedgerPort {

    private static final String INCREMENT = """
            UPDATE usage_counter SET used = used + 1
            WHERE user_id = :user AND kind = :kind AND usage_day = :day AND used < :limit""";
    private static final String INSERT_FIRST = """
            INSERT INTO usage_counter (user_id, kind, usage_day, used) VALUES (:user, :kind, :day, 1)""";
    private static final String DECREMENT = """
            UPDATE usage_counter SET used = used - 1
            WHERE user_id = :user AND kind = :kind AND usage_day = :day AND used > 0""";
    private static final String SELECT_USED = """
            SELECT used FROM usage_counter WHERE user_id = :user AND kind = :kind AND usage_day = :day""";

    private final JdbcClient jdbc;

    public JdbcUsageLedgerAdapter(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc);
    }

    @Override
    public boolean tryConsume(UserId user, UsageKind kind, LocalDate day, int limit) {
        if (limit <= 0) {
            return false;
        }
        if (increment(user, kind, day, limit)) {
            return true;
        }
        try {
            statement(INSERT_FIRST, user, kind, day).update();
            return true;
        } catch (DuplicateKeyException rowAlreadyExists) {
            // Já havia linha: ou chegou no limite, ou outro pedido acabou de criá-la.
            return increment(user, kind, day, limit);
        }
    }

    @Override
    public void release(UserId user, UsageKind kind, LocalDate day) {
        statement(DECREMENT, user, kind, day).update();
    }

    @Override
    public int used(UserId user, UsageKind kind, LocalDate day) {
        return statement(SELECT_USED, user, kind, day).query(Integer.class).optional().orElse(0);
    }

    private boolean increment(UserId user, UsageKind kind, LocalDate day, int limit) {
        return statement(INCREMENT, user, kind, day).param("limit", limit).update() == 1;
    }

    private JdbcClient.StatementSpec statement(String sql, UserId user, UsageKind kind, LocalDate day) {
        return jdbc.sql(sql).param("user", user.value()).param("kind", kind.name()).param("day", day);
    }
}
