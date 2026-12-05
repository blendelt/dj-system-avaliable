package com.crate.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.playlist.PlaylistLimitReachedException;
import com.crate.application.playlist.PlaylistNotFoundException;
import com.crate.application.playlist.PlaylistService;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import com.crate.support.Fixtures;
import com.crate.support.InMemoryPlaylistRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlaylistServiceTest {

    private static final UserId OTHER = UserId.of("google", "7");

    private final InMemoryPlaylistRepository repository = new InMemoryPlaylistRepository();
    private final PlaylistService service = new PlaylistService(repository,
            Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void savesListsAndGetsOnlyTheOwnersPlaylists() {
        var mine = service.create(Fixtures.DJ, "Galpão", Fixtures.brief(60), Fixtures.crate());
        service.create(OTHER, null, Fixtures.brief(60), Fixtures.crate());

        assertThat(service.list(Fixtures.DJ)).containsExactly(mine);
        assertThat(service.get(Fixtures.DJ, mine.id())).isEqualTo(mine);
        assertThatThrownBy(() -> service.get(OTHER, mine.id())).isInstanceOf(PlaylistNotFoundException.class);
        assertThatThrownBy(() -> service.delete(OTHER, mine.id())).isInstanceOf(PlaylistNotFoundException.class);
        assertThat(service.list(Fixtures.DJ)).hasSize(1);
    }

    @Test
    void updatesNameAndContentIndependently() {
        var playlist = service.create(Fixtures.DJ, "a", Fixtures.brief(60), Fixtures.crate());
        var c = Fixtures.crate();
        var oneTrack = new Crate(c.title(), c.summary(), c.tracks().subList(0, 1), c.flow());

        var renamed = service.update(Fixtures.DJ, playlist.id(), Optional.of("b"), Optional.empty(), Optional.empty());
        var changed = service.update(Fixtures.DJ, playlist.id(), Optional.empty(), Optional.of(Fixtures.brief(90)), Optional.of(oneTrack));

        assertThat(renamed.name()).isEqualTo("b");
        assertThat(renamed.trackCount()).isEqualTo(2);
        assertThat(changed.name()).isEqualTo("b");
        assertThat(changed.trackCount()).isEqualTo(1);
        assertThat(changed.brief().setLength().toMinutes()).isEqualTo(90);
        assertThat(service.get(Fixtures.DJ, playlist.id())).isEqualTo(changed);
    }

    @Test
    void deletingTwiceOrAnUnknownIdIsNotFound() {
        var playlist = service.create(Fixtures.DJ, "a", Fixtures.brief(60), Fixtures.crate());

        service.delete(Fixtures.DJ, playlist.id());

        assertThat(service.list(Fixtures.DJ)).isEmpty();
        assertThatThrownBy(() -> service.delete(Fixtures.DJ, playlist.id())).isInstanceOf(PlaylistNotFoundException.class);
        assertThatThrownBy(() -> service.get(Fixtures.DJ, PlaylistId.random())).isInstanceOf(PlaylistNotFoundException.class);
    }

    @Test
    void stopsAtTheLimitPerUser() {
        for (int i = 0; i < Playlist.MAX_PER_USER; i++) {
            service.create(Fixtures.DJ, "p" + i, Fixtures.brief(60), Fixtures.crate());
        }

        assertThatThrownBy(() -> service.create(Fixtures.DJ, "mais uma", Fixtures.brief(60), Fixtures.crate()))
                .isInstanceOf(PlaylistLimitReachedException.class);
        assertThat(service.create(OTHER, "outra pessoa", Fixtures.brief(60), Fixtures.crate())).isNotNull();
    }
}
