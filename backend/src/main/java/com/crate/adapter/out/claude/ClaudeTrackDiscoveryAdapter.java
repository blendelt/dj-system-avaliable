package com.crate.adapter.out.claude;

import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.DiscoveryFailedException.Reason;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Brief;
import com.crate.domain.model.DiscoveredSet;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import java.util.List;
import java.util.function.Supplier;

/** Implementa a descoberta de faixas usando o Claude com busca na web. */
public final class ClaudeTrackDiscoveryAdapter implements TrackDiscoveryPort {

    private final ClaudeSearchSession session;
    private final ClaudePromptFactory prompts;
    private final ClaudeResponseParser parser;

    public ClaudeTrackDiscoveryAdapter(ClaudeSearchSession session, ClaudePromptFactory prompts, ClaudeResponseParser parser) {
        this.session = session;
        this.prompts = prompts;
        this.parser = parser;
    }

    @Override
    public DiscoveredSet discoverSet(Brief brief, List<Slot> slots, ProgressListener listener) {
        return translatingErrors(() -> parser.parseSet(
                session.run(prompts.systemPrompt(), prompts.setPrompt(brief, slots), listener)));
    }

    @Override
    public Track discoverReplacement(ReplaceTrackCommand command, ProgressListener listener) {
        return translatingErrors(() -> parser.parseTrack(
                session.run(prompts.systemPrompt(), prompts.replacementPrompt(command), listener)));
    }

    /** Erros do SDK nunca saem daqui: viram {@link DiscoveryFailedException}. */
    private static <T> T translatingErrors(Supplier<T> call) {
        try {
            return call.get();
        } catch (UnauthorizedException e) {
            throw new DiscoveryFailedException(Reason.UNAUTHORIZED, "Chave da API inválida", e);
        } catch (PermissionDeniedException e) {
            throw new DiscoveryFailedException(Reason.UNAUTHORIZED, "A chave não tem permissão para busca na web", e);
        } catch (RateLimitException e) {
            throw new DiscoveryFailedException(Reason.RATE_LIMITED, "Limite de uso da API atingido", e);
        } catch (AnthropicServiceException e) {
            throw new DiscoveryFailedException(Reason.UNAVAILABLE, "Erro da API do Claude (" + e.statusCode() + ")", e);
        } catch (AnthropicIoException e) {
            throw new DiscoveryFailedException(Reason.UNAVAILABLE, "Sem conexão com a API do Claude", e);
        }
    }
}
