package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.domain.exception.InvalidPlaylistException;
import com.crate.domain.model.Crate;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.support.Fixtures;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaylistTest {

    private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void withoutNameUsesTheCrateTitle() {
        var playlist = Playlist.create(Fixtures.DJ, "  ", Fixtures.brief(60), Fixtures.crate(), T0);

        assertThat(playlist.name()).isEqualTo("Galpão 4AM");
        assertThat(playlist.trackCount()).isEqualTo(2);
        assertThat(playlist.createdAt()).isEqualTo(playlist.updatedAt());
    }

    @Test
    void aVeryLongCrateTitleIsCutButALongNameIsRejected() {
        var c = Fixtures.crate();
        var longTitle = new Crate("x".repeat(300), c.summary(), c.tracks(), c.flow());

        assertThat(Playlist.create(Fixtures.DJ, null, Fixtures.brief(60), longTitle, T0).name()).hasSize(Playlist.MAX_NAME_LENGTH);
        assertThatThrownBy(() -> Playlist.create(Fixtures.DJ, "y".repeat(121), Fixtures.brief(60), c, T0))
                .isInstanceOf(InvalidPlaylistException.class);
    }

    @Test
    void needsAtLeastOneTrack() {
        var empty = new Crate("vazio", "", List.of(), FlowReport.unavailable());

        assertThatThrownBy(() -> Playlist.create(Fixtures.DJ, "x", Fixtures.brief(60), empty, T0))
                .isInstanceOf(InvalidPlaylistException.class);
    }

    @Test
    void renamingAndNewContentKeepIdentityAndMoveUpdatedAt() {
        var playlist = Playlist.create(Fixtures.DJ, "a", Fixtures.brief(60), Fixtures.crate(), T0);
        var later = T0.plusSeconds(60);

        var renamed = playlist.renamed("b", later);
        var c = Fixtures.crate();
        var shorter = renamed.withContent(null, new Crate(c.title(), c.summary(), c.tracks().subList(0, 1), c.flow()), later);

        assertThat(shorter.id()).isEqualTo(playlist.id());
        assertThat(shorter.name()).isEqualTo("b");
        assertThat(shorter.brief()).isEqualTo(playlist.brief());
        assertThat(shorter.trackCount()).isEqualTo(1);
        assertThat(shorter.createdAt()).isEqualTo(T0);
        assertThat(shorter.updatedAt()).isEqualTo(later);
    }

    @Test
    void idParsingIsForgiving() {
        var id = PlaylistId.random();

        assertThat(PlaylistId.parse(id.toString())).contains(id);
        assertThat(PlaylistId.parse("não-é-uuid")).isEmpty();
        assertThat(PlaylistId.parse(null)).isEmpty();
    }
}
