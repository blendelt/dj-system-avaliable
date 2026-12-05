package com.crate.config;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.crate.adapter.out.claude.ClaudeCliSession;
import com.crate.adapter.out.claude.ClaudeClientProvider;
import com.crate.adapter.out.claude.ClaudePromptFactory;
import com.crate.adapter.out.claude.ClaudeProperties.Engine;
import com.crate.adapter.out.claude.ClaudeProperties;
import com.crate.adapter.out.claude.ClaudeResponseParser;
import com.crate.adapter.out.claude.ClaudeSearchSession;
import com.crate.adapter.out.claude.ClaudeTrackDiscoveryAdapter;
import com.crate.adapter.out.claude.SearchSession;
import com.crate.application.port.out.TrackDiscoveryPort;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/**
 * Monta o adaptador do Claude e escolhe o motor: a API (chave no servidor) ou o Claude Code
 * logado nesta máquina. O Claude Code usa a assinatura pessoal de quem roda o backend, então só
 * vale no modo local (um usuário só); com login de várias pessoas, só a API.
 */
@Configuration
@EnableConfigurationProperties(ClaudeProperties.class)
public class ClaudeConfig {

    private static final Logger log = LoggerFactory.getLogger(ClaudeConfig.class);

    @Bean(destroyMethod = "")
    ClaudeClientProvider claudeClientProvider(ClaudeProperties properties) {
        if (!properties.hasApiKey()) {
            return ClaudeClientProvider.unconfigured();
        }
        return new ClaudeClientProvider(AnthropicOkHttpClient.builder().apiKey(properties.apiKey()).build());
    }

    @Bean
    SearchSession searchSession(ClaudeProperties properties, AuthProperties auth, ClaudeClientProvider clients, ObjectMapper mapper) {
        var engine = chooseEngine(properties, auth.mode());
        if (engine == Engine.CLI) {
            log.info("Motor: Claude Code desta máquina (comando '{}'), com a conta logada nele.", properties.cliCommand());
            return new ClaudeCliSession(properties, mapper);
        }
        if (properties.hasApiKey()) {
            log.info("Motor: API do Claude (modelo {}).", properties.model());
        } else {
            log.warn("Sem motor do Claude: defina ANTHROPIC_API_KEY ou, no modo local, faça login no Claude Code. "
                    + "A descoberta de faixas vai responder com erro até lá.");
        }
        return new ClaudeSearchSession(clients, properties, mapper);
    }

    static Engine chooseEngine(ClaudeProperties properties, AuthProperties.Mode mode) {
        var local = mode == AuthProperties.Mode.LOCAL;
        return switch (properties.engine()) {
            case API -> Engine.API;
            case CLI -> {
                if (!local) {
                    throw new IllegalStateException("CRATE_CLAUDE_ENGINE=cli só funciona com CRATE_AUTH_MODE=local: "
                            + "o Claude Code usa a assinatura pessoal de quem roda o backend e não pode atender outras pessoas.");
                }
                yield Engine.CLI;
            }
            case AUTO -> properties.hasApiKey() || !local ? Engine.API : Engine.CLI;
        };
    }

    @Bean
    TrackDiscoveryPort trackDiscoveryPort(SearchSession session, ObjectMapper mapper) {
        return new ClaudeTrackDiscoveryAdapter(
                session,
                new ClaudePromptFactory(Clock.systemDefaultZone()),
                new ClaudeResponseParser(mapper));
    }
}
