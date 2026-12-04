package com.crate.config;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.crate.adapter.out.claude.ClaudeClientProvider;
import com.crate.adapter.out.claude.ClaudePromptFactory;
import com.crate.adapter.out.claude.ClaudeProperties;
import com.crate.adapter.out.claude.ClaudeResponseParser;
import com.crate.adapter.out.claude.ClaudeSearchSession;
import com.crate.adapter.out.claude.ClaudeTrackDiscoveryAdapter;
import com.crate.application.port.out.TrackDiscoveryPort;
import java.time.Clock;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Monta o adaptador do Claude. */
@Configuration
@EnableConfigurationProperties(ClaudeProperties.class)
public class ClaudeConfig {

    @Bean(destroyMethod = "")
    ClaudeClientProvider claudeClientProvider(ClaudeProperties properties) {
        if (!properties.hasApiKey()) {
            LoggerFactory.getLogger(ClaudeConfig.class)
                    .warn("ANTHROPIC_API_KEY não definida: a descoberta de faixas vai responder com erro até ser configurada.");
            return ClaudeClientProvider.unconfigured();
        }
        return new ClaudeClientProvider(AnthropicOkHttpClient.builder().apiKey(properties.apiKey()).build());
    }

    @Bean
    TrackDiscoveryPort trackDiscoveryPort(ClaudeClientProvider clients, ClaudeProperties properties, ObjectMapper mapper) {
        return new ClaudeTrackDiscoveryAdapter(
                new ClaudeSearchSession(clients, properties, mapper),
                new ClaudePromptFactory(Clock.systemDefaultZone()),
                new ClaudeResponseParser(mapper));
    }
}
