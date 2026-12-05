package com.crate.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Login. {@code oauth} (padrão): entra com GitHub e/ou Google; só aparecem os provedores com
 * client id configurado. {@code local}: sem login, um único usuário de desenvolvimento.
 */
@ConfigurationProperties("crate.auth")
public record AuthProperties(Mode mode, Provider github, Provider google) {

    public enum Mode { OAUTH, LOCAL }

    public record Provider(String clientId, String clientSecret) {
        public boolean configured() {
            return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
        }
    }

    public AuthProperties {
        mode = mode == null ? Mode.OAUTH : mode;
        github = github == null ? new Provider(null, null) : github;
        google = google == null ? new Provider(null, null) : google;
    }

    /** Provedores com credenciais, na ordem em que aparecem na tela. */
    public Map<String, Provider> configuredProviders() {
        var providers = new LinkedHashMap<String, Provider>();
        if (github.configured()) {
            providers.put("github", github);
        }
        if (google.configured()) {
            providers.put("google", google);
        }
        return providers;
    }
}
