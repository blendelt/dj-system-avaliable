package com.crate.adapter.in.web.auth;

import com.crate.domain.model.UserId;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

/**
 * Converte a autenticação do Spring Security em {@link CurrentUser}.
 * GitHub e Google chamam os mesmos dados por nomes diferentes; a diferença fica só aqui.
 */
public final class CurrentUsers {

    private static final String FALLBACK_NAME = "DJ";

    private CurrentUsers() {
    }

    public static Optional<CurrentUser> from(Authentication authentication) {
        if (authentication instanceof LocalUserAuthentication local) {
            return Optional.of(local.user());
        }
        if (authentication instanceof OAuth2AuthenticationToken oauth && oauth.isAuthenticated()) {
            return Optional.of(fromOAuth(oauth));
        }
        return Optional.empty();
    }

    public static CurrentUser require(Authentication authentication) {
        return from(authentication).orElseThrow(NotSignedInException::new);
    }

    private static CurrentUser fromOAuth(OAuth2AuthenticationToken token) {
        String provider = token.getAuthorizedClientRegistrationId();
        Map<String, Object> attributes = token.getPrincipal().getAttributes();
        String name = firstText(attributes, "name", "login").orElse(FALLBACK_NAME);
        Optional<String> avatar = firstText(attributes, "avatar_url", "picture").filter(url -> url.startsWith("https://"));
        return new CurrentUser(UserId.of(provider, token.getName()), name, avatar, provider);
    }

    private static Optional<String> firstText(Map<String, Object> attributes, String... keys) {
        return Stream.of(keys)
                .map(attributes::get)
                .filter(String.class::isInstance)
                .map(value -> ((String) value).strip())
                .filter(value -> !value.isEmpty())
                .findFirst();
    }
}
