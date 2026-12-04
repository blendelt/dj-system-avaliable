package com.crate.config;

import com.crate.adapter.in.web.auth.LocalUserFilter;
import com.crate.adapter.in.web.auth.LoginOptions;
import jakarta.servlet.DispatcherType;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Segurança da API:
 * <ul>
 *   <li>{@code GET /api/me} e o health são públicos; o resto de {@code /api/**} exige login (401 em JSON, sem redirect);</li>
 *   <li>login OAuth2 (GitHub/Google) com sessão em cookie HttpOnly; o frontend é servido na mesma origem;</li>
 *   <li>CSRF no modo SPA: o token vai no cookie {@code XSRF-TOKEN} e volta no cabeçalho {@code X-XSRF-TOKEN}.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties({AuthProperties.class, QuotaProperties.class})
public class SecurityConfig {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    LoginOptions loginOptions(AuthProperties auth) {
        var mode = auth.mode().name().toLowerCase(Locale.ROOT);
        var providers = auth.mode() == AuthProperties.Mode.LOCAL ? List.<String>of()
                : List.copyOf(auth.configuredProviders().keySet());
        return new LoginOptions(mode, providers);
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AuthProperties auth) throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/me", "/actuator/health").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
                .csrf(csrf -> csrf.spa())
                .logout(logout -> logout
                        .logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/logout"))
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));

        if (auth.mode() == AuthProperties.Mode.LOCAL) {
            LOG.warn("Login DESLIGADO (crate.auth.mode=local): todo mundo entra como o mesmo usuário. Use só em desenvolvimento.");
            http.addFilterBefore(new LocalUserFilter(), AnonymousAuthenticationFilter.class);
        } else {
            configureOAuth(http, auth);
        }
        return http.build();
    }

    private static void configureOAuth(HttpSecurity http, AuthProperties auth) throws Exception {
        List<ClientRegistration> registrations = auth.configuredProviders().entrySet().stream()
                .map(entry -> provider(entry.getKey())
                        .getBuilder(entry.getKey())
                        .clientId(entry.getValue().clientId())
                        .clientSecret(entry.getValue().clientSecret())
                        .build())
                .toList();
        if (registrations.isEmpty()) {
            LOG.warn("Nenhum provedor de login configurado (GITHUB_CLIENT_ID / GOOGLE_CLIENT_ID). "
                    + "Ninguém consegue entrar; para desenvolver sem login use CRATE_AUTH_MODE=local.");
            return;
        }
        http.oauth2Login(login -> login
                .clientRegistrationRepository(new InMemoryClientRegistrationRepository(registrations))
                .loginPage("/")
                .defaultSuccessUrl("/", true)
                .failureUrl("/?login=erro"));
    }

    private static CommonOAuth2Provider provider(String id) {
        return switch (id) {
            case "github" -> CommonOAuth2Provider.GITHUB;
            case "google" -> CommonOAuth2Provider.GOOGLE;
            default -> throw new IllegalArgumentException("Provedor desconhecido: " + id);
        };
    }
}
