package com.crate.adapter.out.persistence;

import com.crate.application.port.out.ReferenceLibraryPort;
import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Biblioteca de referências em SQL. Toda consulta filtra por {@code user_id}. */
public final class JdbcReferenceLibraryAdapter implements ReferenceLibraryPort {

    private final JdbcClient jdbc;

    public JdbcReferenceLibraryAdapter(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc);
    }

    @Override
    public List<SavedReference> findByOwner(UserId owner) {
        return jdbc.sql("SELECT kind, name FROM saved_reference WHERE user_id = :user ORDER BY kind, name_key")
                .param("user", owner.value())
                .query((rs, row) -> new SavedReference(ReferenceKind.valueOf(rs.getString("kind")), rs.getString("name")))
                .list();
    }

    @Override
    public boolean add(UserId owner, SavedReference reference, Instant savedAt) {
        try {
            return jdbc.sql("""
                            INSERT INTO saved_reference (user_id, kind, name, name_key, saved_at)
                            VALUES (:user, :kind, :value, :key, :at)""")
                    .param("user", owner.value()).param("kind", reference.kind().name())
                    .param("value", reference.value()).param("key", reference.key())
                    .param("at", savedAt.atOffset(ZoneOffset.UTC))
                    .update() == 1;
        } catch (DuplicateKeyException alreadySaved) {
            return false;
        }
    }

    @Override
    public boolean delete(UserId owner, ReferenceKind kind, String key) {
        return jdbc.sql("DELETE FROM saved_reference WHERE user_id = :user AND kind = :kind AND name_key = :key")
                .param("user", owner.value()).param("kind", kind.name()).param("key", key)
                .update() > 0;
    }

    @Override
    public int countByOwner(UserId owner) {
        return jdbc.sql("SELECT COUNT(*) FROM saved_reference WHERE user_id = :user")
                .param("user", owner.value())
                .query(Integer.class).single();
    }
}
