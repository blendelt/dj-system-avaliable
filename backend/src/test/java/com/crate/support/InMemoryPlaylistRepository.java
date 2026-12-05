package com.crate.support;

import com.crate.application.port.out.PlaylistRepositoryPort;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Repositório em memória para testar os casos de uso sem banco. */
public final class InMemoryPlaylistRepository implements PlaylistRepositoryPort {

    private final Map<PlaylistId, Playlist> rows = new LinkedHashMap<>();

    @Override
    public void save(Playlist playlist) {
        var existing = rows.get(playlist.id());
        if (existing == null || existing.owner().equals(playlist.owner())) {
            rows.put(playlist.id(), playlist);
        }
    }

    @Override
    public List<Playlist> findByOwner(UserId owner) {
        return rows.values().stream().filter(p -> p.owner().equals(owner))
                .sorted(Comparator.comparing(Playlist::updatedAt).reversed()).toList();
    }

    @Override
    public Optional<Playlist> find(UserId owner, PlaylistId id) {
        return Optional.ofNullable(rows.get(id)).filter(p -> p.owner().equals(owner));
    }

    @Override
    public boolean delete(UserId owner, PlaylistId id) {
        return find(owner, id).map(p -> rows.remove(id) != null).orElse(false);
    }

    @Override
    public int countByOwner(UserId owner) {
        return findByOwner(owner).size();
    }
}
