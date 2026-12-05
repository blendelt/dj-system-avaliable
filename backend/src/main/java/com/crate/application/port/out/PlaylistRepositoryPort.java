package com.crate.application.port.out;

import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import java.util.List;
import java.util.Optional;

/** Porta de saída: onde as playlists ficam guardadas. Toda consulta é filtrada pelo dono. */
public interface PlaylistRepositoryPort {

    /** Cria ou atualiza (mesmo id e mesmo dono). */
    void save(Playlist playlist);

    /** Mais recentes primeiro (pela última alteração). */
    List<Playlist> findByOwner(UserId owner);

    Optional<Playlist> find(UserId owner, PlaylistId id);

    /** @return false se não existia (ou é de outra pessoa) */
    boolean delete(UserId owner, PlaylistId id);

    int countByOwner(UserId owner);
}
