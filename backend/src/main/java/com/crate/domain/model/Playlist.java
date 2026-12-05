package com.crate.domain.model;

import com.crate.domain.exception.InvalidPlaylistException;
import java.time.Instant;
import java.util.Objects;

/**
 * Um crate que o DJ guardou: nome, o briefing que o gerou (para reabrir e reavaliar a fluidez)
 * e as faixas na ordem final. Pertence a um único usuário.
 */
public record Playlist(
        PlaylistId id,
        UserId owner,
        String name,
        Brief brief,
        Crate crate,
        Instant createdAt,
        Instant updatedAt) {

    public static final int MAX_NAME_LENGTH = 120;
    public static final int MAX_TRACKS = 60;
    /** Quantas playlists cada usuário pode guardar. */
    public static final int MAX_PER_USER = 200;

    public Playlist {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(brief, "brief");
        Objects.requireNonNull(crate, "crate");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        name = cleanName(name, crate);
        if (crate.tracks().isEmpty()) {
            throw new InvalidPlaylistException("A playlist precisa de pelo menos uma faixa");
        }
        if (crate.tracks().size() > MAX_TRACKS) {
            throw new InvalidPlaylistException("No máximo %d faixas por playlist".formatted(MAX_TRACKS));
        }
        if (updatedAt.isBefore(createdAt)) {
            throw new InvalidPlaylistException("Data de alteração anterior à de criação");
        }
    }

    /** Nova playlist; sem nome, usa o título do crate. */
    public static Playlist create(UserId owner, String name, Brief brief, Crate crate, Instant now) {
        return new Playlist(PlaylistId.random(), owner, name, brief, crate, now, now);
    }

    public Playlist renamed(String newName, Instant now) {
        return new Playlist(id, owner, newName, brief, crate, createdAt, later(now));
    }

    /** Troca o conteúdo (faixas e, se veio, o briefing), mantendo nome e identidade. */
    public Playlist withContent(Brief newBrief, Crate newCrate, Instant now) {
        return new Playlist(id, owner, name, newBrief == null ? brief : newBrief, newCrate, createdAt, later(now));
    }

    public int trackCount() {
        return crate.tracks().size();
    }

    private Instant later(Instant now) {
        return now.isBefore(createdAt) ? createdAt : now;
    }

    private static String cleanName(String raw, Crate crate) {
        var name = raw == null ? "" : raw.strip();
        if (name.isEmpty()) {
            var title = crate.title() == null || crate.title().isBlank() ? "Playlist sem nome" : crate.title().strip();
            return title.length() > MAX_NAME_LENGTH ? title.substring(0, MAX_NAME_LENGTH).strip() : title;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidPlaylistException("Nome longo demais (máx. %d caracteres)".formatted(MAX_NAME_LENGTH));
        }
        return name;
    }
}
