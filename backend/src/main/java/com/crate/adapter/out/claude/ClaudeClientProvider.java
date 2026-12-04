package com.crate.adapter.out.claude;

import com.anthropic.client.AnthropicClient;
import com.crate.application.port.out.DiscoveryFailedException;
import java.util.Optional;

/** Guarda o cliente do Claude quando há chave; sem chave a aplicação sobe e avisa na hora do uso. */
public final class ClaudeClientProvider {

    private final AnthropicClient client;

    public ClaudeClientProvider(AnthropicClient client) {
        this.client = client;
    }

    public static ClaudeClientProvider unconfigured() {
        return new ClaudeClientProvider(null);
    }

    public Optional<AnthropicClient> client() {
        return Optional.ofNullable(client);
    }

    public AnthropicClient require() {
        return client().orElseThrow(() -> new DiscoveryFailedException(
                DiscoveryFailedException.Reason.NOT_CONFIGURED,
                "ANTHROPIC_API_KEY não configurada"));
    }
}
