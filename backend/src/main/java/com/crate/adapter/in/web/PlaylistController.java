package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.CurrentUsers;
import com.crate.adapter.in.web.dto.CreatePlaylistRequest;
import com.crate.adapter.in.web.dto.PlaylistDto;
import com.crate.adapter.in.web.dto.UpdatePlaylistRequest;
import com.crate.application.playlist.PlaylistNotFoundException;
import com.crate.application.port.in.ManagePlaylistsUseCase;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.UserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Playlists do usuário logado. Ninguém vê, altera ou apaga a playlist de outra pessoa (responde 404). */
@RestController
@RequestMapping("/api/playlists")
public class PlaylistController {

    private final ManagePlaylistsUseCase playlists;
    private final WebMapper mapper = new WebMapper();

    public PlaylistController(ManagePlaylistsUseCase playlists) {
        this.playlists = playlists;
    }

    @GetMapping
    public List<PlaylistDto> list(Authentication authentication) {
        return playlists.list(owner(authentication)).stream().map(mapper::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlaylistDto create(@Valid @RequestBody CreatePlaylistRequest request, Authentication authentication) {
        var created = playlists.create(owner(authentication), request.name(),
                mapper.toBrief(request.brief()), mapper.toCrate(request.crate()));
        return mapper.toDto(created);
    }

    @GetMapping("/{id}")
    public PlaylistDto get(@PathVariable String id, Authentication authentication) {
        return mapper.toDto(playlists.get(owner(authentication), parse(id)));
    }

    @PatchMapping("/{id}")
    public PlaylistDto update(@PathVariable String id, @Valid @RequestBody UpdatePlaylistRequest request,
                              Authentication authentication) {
        var updated = playlists.update(owner(authentication), parse(id),
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.brief()).map(mapper::toBrief),
                Optional.ofNullable(request.crate()).map(mapper::toCrate));
        return mapper.toDto(updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, Authentication authentication) {
        playlists.delete(owner(authentication), parse(id));
    }

    private static UserId owner(Authentication authentication) {
        return CurrentUsers.require(authentication).id();
    }

    private static PlaylistId parse(String id) {
        return PlaylistId.parse(id).orElseThrow(PlaylistNotFoundException::new);
    }
}
