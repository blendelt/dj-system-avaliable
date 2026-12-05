package com.crate.adapter.out.claude;

import com.anthropic.core.http.StreamResponse;
import com.anthropic.helpers.MessageAccumulator;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.RawMessageStreamEvent;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.WebFetchTool20260209;
import com.anthropic.models.messages.WebSearchTool20260209;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.progress.ProgressListener;
import tools.jackson.databind.ObjectMapper;

/**
 * Uma conversa com o Claude usando busca e leitura de páginas na web.
 * Cuida do streaming, do progresso e da retomada quando a API pausa o turno ({@code pause_turn}).
 */
public final class ClaudeSearchSession implements SearchSession {

    private final ClaudeClientProvider clients;
    private final ClaudeProperties properties;
    private final ObjectMapper mapper;

    public ClaudeSearchSession(ClaudeClientProvider clients, ClaudeProperties properties, ObjectMapper mapper) {
        this.clients = clients;
        this.properties = properties;
        this.mapper = mapper;
    }

    /** Roda a pesquisa e devolve todo o texto escrito pelo modelo. */
    @Override
    public String run(String systemPrompt, String userPrompt, ProgressListener listener) {
        var client = clients.require();
        var params = MessageCreateParams.builder()
                .model(properties.model())
                .maxTokens(properties.maxTokens())
                .system(systemPrompt)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.of(properties.effort())).build())
                .addTool(WebSearchTool20260209.builder().maxUses((long) properties.maxSearches()).build())
                .addTool(WebFetchTool20260209.builder().maxUses((long) properties.maxPageFetches()).build())
                .addUserMessage(userPrompt);

        var text = new StringBuilder();
        for (int turn = 0; turn <= properties.maxContinuations(); turn++) {
            var accumulator = MessageAccumulator.create();
            var tracker = new StreamProgressTracker(listener, mapper);
            try (StreamResponse<RawMessageStreamEvent> stream = client.messages().createStreaming(params.build())) {
                stream.stream().forEach(event -> {
                    accumulator.accumulate(event);
                    tracker.accept(event);
                });
            }
            Message message = accumulator.message();
            message.content().forEach(block -> block.text().ifPresent(t -> text.append(t.text())));

            var stopReason = message.stopReason().orElse(StopReason.END_TURN);
            if (StopReason.REFUSAL.equals(stopReason)) {
                throw new DiscoveryFailedException(DiscoveryFailedException.Reason.REFUSED, "O Claude recusou o pedido");
            }
            if (!StopReason.PAUSE_TURN.equals(stopReason)) {
                return text.toString();
            }
            params.addMessage(message); // o servidor retoma de onde parou
        }
        throw new DiscoveryFailedException(DiscoveryFailedException.Reason.UNAVAILABLE, "A pesquisa passou do limite de etapas");
    }
}
