package com.crate.adapter.in.web;

import com.crate.adapter.in.web.dto.ErrorDto;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.progress.ProgressListener;
import com.crate.application.quota.QuotaExceededException;
import com.crate.domain.exception.DomainException;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Roda um caso de uso demorado numa thread virtual e transmite o progresso por SSE:
 * eventos {@code progress}, depois {@code done} ou {@code error}.
 */
final class SseStreamer {

    private static final Logger LOG = LoggerFactory.getLogger(SseStreamer.class);
    private static final Duration TIMEOUT = Duration.ofMinutes(6);

    private final ExecutorService executor;
    private final WebMapper mapper;

    SseStreamer(ExecutorService executor, WebMapper mapper) {
        this.executor = executor;
        this.mapper = mapper;
    }

    SseEmitter stream(Function<ProgressListener, Object> task) {
        var emitter = new SseEmitter(TIMEOUT.toMillis());
        var future = executor.submit(() -> {
            try {
                Object result = task.apply(event -> send(emitter, "progress", mapper.toDto(event)));
                send(emitter, "done", result);
                emitter.complete();
            } catch (DiscoveryFailedException e) {
                LOG.warn("Descoberta falhou ({}): {}", e.reason(), e.getMessage());
                finishWithError(emitter, ErrorMessages.of(e));
            } catch (QuotaExceededException e) {
                finishWithError(emitter, ErrorMessages.of(e));
            } catch (DomainException e) {
                finishWithError(emitter, new ErrorDto("INVALID_INPUT", e.getMessage()));
            } catch (ClientGoneException e) {
                emitter.complete();
            } catch (RuntimeException e) {
                LOG.error("Erro inesperado", e);
                finishWithError(emitter, new ErrorDto("INTERNAL", "Erro inesperado no servidor. Tente de novo."));
            }
        });
        emitter.onTimeout(() -> future.cancel(true));
        emitter.onError(e -> future.cancel(true));
        return emitter;
    }

    private void finishWithError(SseEmitter emitter, ErrorDto error) {
        try {
            send(emitter, "error", error);
            emitter.complete();
        } catch (ClientGoneException ignored) {
            emitter.complete();
        }
    }

    private static void send(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            throw new ClientGoneException(e);
        }
    }

    /** O navegador fechou a conexão; paramos de trabalhar para ele. */
    private static final class ClientGoneException extends RuntimeException {
        ClientGoneException(Throwable cause) {
            super(cause);
        }
    }
}
