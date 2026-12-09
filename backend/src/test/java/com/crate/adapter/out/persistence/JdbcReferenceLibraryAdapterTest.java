package com.crate.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import com.crate.support.Fixtures;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Roda o SQL de verdade (H2 em modo PostgreSQL) com o schema do Flyway. */
class JdbcReferenceLibraryAdapterTest {

    private static final UserId OTHER = UserId.of("google", "7");
    private static final Instant T0 = Instant.parse("2026-12-09T10:00:00Z");

    private JdbcReferenceLibraryAdapter library;

    @BeforeEach
    void freshDatabase() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Flyway.configure().dataSource(dataSource).load().migrate();
        library = new JdbcReferenceLibraryAdapter(JdbcClient.create(dataSource));
    }

    @Test
    void storesSortsAndFiltersByOwner() {
        assertThat(library.add(Fixtures.DJ, new SavedReference(ReferenceKind.TRACK, "Tale Of Us – Nova"), T0)).isTrue();
        assertThat(library.add(Fixtures.DJ, new SavedReference(ReferenceKind.ARTIST, "Mind Against"), T0)).isTrue();
        assertThat(library.add(Fixtures.DJ, new SavedReference(ReferenceKind.ARTIST, "Âme"), T0)).isTrue();
        assertThat(library.add(Fixtures.DJ, new SavedReference(ReferenceKind.ARTIST, "innellea"), T0)).isTrue();
        library.add(OTHER, new SavedReference(ReferenceKind.ARTIST, "Barac"), T0);

        assertThat(library.findByOwner(Fixtures.DJ)).extracting(SavedReference::value)
                .containsExactly("innellea", "Mind Against", "Âme", "Tale Of Us – Nova");
        assertThat(library.countByOwner(Fixtures.DJ)).isEqualTo(4);
        assertThat(library.countByOwner(OTHER)).isEqualTo(1);
    }

    @Test
    void duplicateIgnoringCaseIsRefusedQuietly() {
        library.add(Fixtures.DJ, new SavedReference(ReferenceKind.ARTIST, "Âme"), T0);

        assertThat(library.add(Fixtures.DJ, new SavedReference(ReferenceKind.ARTIST, "ÂME"), T0)).isFalse();
        assertThat(library.add(OTHER, new SavedReference(ReferenceKind.ARTIST, "Âme"), T0)).isTrue();
        assertThat(library.findByOwner(Fixtures.DJ)).extracting(SavedReference::value).containsExactly("Âme");
    }

    @Test
    void deleteOnlyTouchesTheOwnersReference() {
        var ame = new SavedReference(ReferenceKind.ARTIST, "Âme");
        library.add(Fixtures.DJ, ame, T0);
        library.add(OTHER, ame, T0);

        assertThat(library.delete(OTHER, ReferenceKind.ARTIST, ame.key())).isTrue();
        assertThat(library.delete(OTHER, ReferenceKind.ARTIST, ame.key())).isFalse();
        assertThat(library.delete(Fixtures.DJ, ReferenceKind.TRACK, ame.key())).isFalse();
        assertThat(library.findByOwner(Fixtures.DJ)).containsExactly(ame);
    }
}
