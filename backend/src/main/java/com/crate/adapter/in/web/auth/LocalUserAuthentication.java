package com.crate.adapter.in.web.auth;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** Autenticação do modo local (desenvolvimento): um único usuário, sem provedor externo. */
public final class LocalUserAuthentication extends AbstractAuthenticationToken {

    private final CurrentUser user;

    public LocalUserAuthentication(CurrentUser user) {
        super(List.of(new SimpleGrantedAuthority("ROLE_USER")));
        this.user = user;
        setAuthenticated(true);
    }

    public CurrentUser user() {
        return user;
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public Object getPrincipal() {
        return user.id().value();
    }
}
