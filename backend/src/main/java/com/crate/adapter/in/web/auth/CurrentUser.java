package com.crate.adapter.in.web.auth;

import com.crate.domain.model.UserId;
import java.util.Objects;
import java.util.Optional;

/** Quem está logado, do jeito que a interface precisa mostrar. */
public record CurrentUser(UserId id, String name, Optional<String> avatarUrl, String provider) {

    public CurrentUser {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        avatarUrl = avatarUrl == null ? Optional.empty() : avatarUrl;
        Objects.requireNonNull(provider, "provider");
    }
}
