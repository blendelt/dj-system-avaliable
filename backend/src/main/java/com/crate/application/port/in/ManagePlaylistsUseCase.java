package com.crate.application.port.in;

import com.crate.domain.model.Brief;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import java.util.List;
import java.util.Optional;

/**
 * Guardar, listar, renomear, atualizar e apagar playlists. Cada usuário só enxerga as suas.
 *
 * @throws com.crate.application.playlist.PlaylistNotFoundException quando o id não existe para esse usuário
 */
public interface ManagePlaylistsUseCase {

    /** @throws com.crate.application.playlist.PlaylistLimitReachedException ao passar do limite por usuário */
    Playlist create(UserId owner, String name, Brief brief, Crate crate);

    List<Playlist> list(UserId owner);

    Playlist get(UserId owner, PlaylistId id);

    /** Muda o nome e/ou o conteúdo; o que vier vazio fica como está. */
    Playlist update(UserId owner, PlaylistId id, Optional<String> name, Optional<Brief> brief, Optional<Crate> crate);

    void delete(UserId owner, PlaylistId id);
}
