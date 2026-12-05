package com.crate.application.playlist;

import com.crate.application.port.in.ManagePlaylistsUseCase;
import com.crate.application.port.out.PlaylistRepositoryPort;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Casos de uso das playlists. As regras de conteúdo ficam em {@link Playlist}. */
public final class PlaylistService implements ManagePlaylistsUseCase {

    private final PlaylistRepositoryPort repository;
    private final Clock clock;

    public PlaylistService(PlaylistRepositoryPort repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Playlist create(UserId owner, String name, Brief brief, Crate crate) {
        if (repository.countByOwner(owner) >= Playlist.MAX_PER_USER) {
            throw new PlaylistLimitReachedException(Playlist.MAX_PER_USER);
        }
        var playlist = Playlist.create(owner, name, brief, crate, clock.instant());
        repository.save(playlist);
        return playlist;
    }

    @Override
    public List<Playlist> list(UserId owner) {
        return repository.findByOwner(owner);
    }

    @Override
    public Playlist get(UserId owner, PlaylistId id) {
        return repository.find(owner, id).orElseThrow(PlaylistNotFoundException::new);
    }

    @Override
    public Playlist update(UserId owner, PlaylistId id, Optional<String> name, Optional<Brief> brief, Optional<Crate> crate) {
        var playlist = get(owner, id);
        var now = clock.instant();
        if (crate.isPresent()) {
            playlist = playlist.withContent(brief.orElse(null), crate.get(), now);
        } else if (brief.isPresent()) {
            playlist = playlist.withContent(brief.get(), playlist.crate(), now);
        }
        if (name.isPresent()) {
            playlist = playlist.renamed(name.get(), now);
        }
        repository.save(playlist);
        return playlist;
    }

    @Override
    public void delete(UserId owner, PlaylistId id) {
        if (!repository.delete(owner, id)) {
            throw new PlaylistNotFoundException();
        }
    }
}
