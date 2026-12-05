package com.crate.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.domain.model.Crate;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.Stars;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.TransitionQuality;
import com.crate.domain.model.UserId;
import com.crate.support.Fixtures;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

/** Roda o SQL de verdade (H2 em modo PostgreSQL) com o schema do Flyway. */
class JdbcPlaylistRepositoryAdapterTest {

    private static final UserId OTHER = UserId.of("google", "7");
    private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");

    private JdbcPlaylistRepositoryAdapter repository;

    @BeforeEach
    void freshDatabase() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Flyway.configure().dataSource(dataSource).load().migrate();
        repository = new JdbcPlaylistRepositoryAdapter(JdbcClient.create(dataSource), JsonMapper.builder().build());
    }

    @Test
    void roundTripKeepsEverything() {
        var playlist = Playlist.create(Fixtures.DJ, "Galpão", Fixtures.brief(60), Fixtures.crate(), T0);

        repository.save(playlist);
        var loaded = repository.find(Fixtures.DJ, playlist.id()).orElseThrow();

        assertThat(loaded.id()).isEqualTo(playlist.id());
        assertThat(loaded.name()).isEqualTo("Galpão");
        assertThat(loaded.brief()).isEqualTo(playlist.brief());
        assertThat(loaded.createdAt()).isEqualTo(T0);
        assertThat(loaded.crate().title()).isEqualTo("Galpão 4AM");
        assertThat(loaded.crate().flow()).isEqualTo(playlist.crate().flow());
        var first = loaded.crate().tracks().getFirst();
        assertThat(first.displayName()).isEqualTo("Âme – Rej");
        assertThat(first.key().orElseThrow().notation()).isEqualTo("8A");
        assertThat(first.source()).hasValueSatisfying(uri -> assertThat(uri.getHost()).isEqualTo("www.beatport.com"));
        assertThat(first.verified()).isTrue();
        assertThat(first.popularity()).contains(Popularity.KNOWN);
        assertThat(first.label()).contains("Innervisions");
        assertThat(first.stars()).contains(new Stars(2));
        assertThat(first.color()).contains(TrackColor.PURPLE);
        assertThat(loaded.crate().tracks().get(1).color()).isEmpty();
        assertThat(loaded.crate().tracks().get(1).popularity()).contains(Popularity.RARE);
        assertThat(loaded.crate().flow().transitions().getFirst().quality()).isEqualTo(TransitionQuality.SMOOTH);
    }

    @Test
    void saveUpdatesTheSameRowAndListsNewestFirst() {
        var older = Playlist.create(Fixtures.DJ, "antiga", Fixtures.brief(60), Fixtures.crate(), T0);
        var newer = Playlist.create(Fixtures.DJ, "nova", Fixtures.brief(60), Fixtures.crate(), T0.plusSeconds(10));
        repository.save(older);
        repository.save(newer);

        var c = Fixtures.crate();
        repository.save(older.withContent(null, new Crate(c.title(), c.summary(), c.tracks().subList(0, 1), c.flow()),
                T0.plusSeconds(20)).renamed("antiga, editada", T0.plusSeconds(20)));

        assertThat(repository.countByOwner(Fixtures.DJ)).isEqualTo(2);
        assertThat(repository.findByOwner(Fixtures.DJ)).extracting(Playlist::name).containsExactly("antiga, editada", "nova");
        assertThat(repository.find(Fixtures.DJ, older.id()).orElseThrow().trackCount()).isEqualTo(1);
    }

    @Test
    void nobodyReadsChangesOrDeletesSomeoneElsesPlaylist() {
        var mine = Playlist.create(Fixtures.DJ, "minha", Fixtures.brief(60), Fixtures.crate(), T0);
        repository.save(mine);

        var hijack = new Playlist(mine.id(), OTHER, "roubada", mine.brief(), mine.crate(), T0, T0.plusSeconds(5));
        try {
            repository.save(hijack);
        } catch (RuntimeException duplicateId) {
            // a chave primária impede criar outra linha com o mesmo id
        }

        assertThat(repository.find(OTHER, mine.id())).isEmpty();
        assertThat(repository.findByOwner(OTHER)).isEmpty();
        assertThat(repository.delete(OTHER, mine.id())).isFalse();
        assertThat(repository.find(Fixtures.DJ, mine.id()).orElseThrow().name()).isEqualTo("minha");
        assertThat(repository.delete(Fixtures.DJ, mine.id())).isTrue();
        assertThat(repository.countByOwner(Fixtures.DJ)).isZero();
    }
}
