package com.crate.adapter.in.web.auth;

import com.crate.domain.model.UserId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Modo local: todo pedido entra como o mesmo usuário de desenvolvimento.
 * Só é registrado quando {@code crate.auth.mode=local}; nunca use em produção.
 */
public final class LocalUserFilter extends OncePerRequestFilter {

    public static final CurrentUser LOCAL_USER =
            new CurrentUser(UserId.of("local", "dev"), "DJ local", Optional.empty(), "local");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof LocalUserAuthentication)) {
            var newContext = SecurityContextHolder.createEmptyContext();
            newContext.setAuthentication(new LocalUserAuthentication(LOCAL_USER));
            SecurityContextHolder.setContext(newContext);
        }
        chain.doFilter(request, response);
    }
}
