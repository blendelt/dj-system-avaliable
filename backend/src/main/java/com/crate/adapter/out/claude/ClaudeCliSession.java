package com.crate.adapter.out.claude;

import com.crate.application.port.out.DiscoveryFailedException.Reason;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.progress.ProgressListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;

/**
 * Pesquisa usando o Claude Code instalado e logado nesta máquina ({@code claude -p}), com a conta
 * de quem roda o backend. Só busca e leitura de páginas ficam liberadas; nada de terminal ou arquivos.
 * Roda numa pasta temporária vazia, sem MCP, sem comandos e sem salvar a sessão.
 */
public final class ClaudeCliSession implements SearchSession {

    private static final Logger log = LoggerFactory.getLogger(ClaudeCliSession.class);
    private static final String WEB_TOOLS = "WebSearch,WebFetch";

    private final ClaudeProperties properties;
    private final ObjectMapper mapper;

    public ClaudeCliSession(ClaudeProperties properties, ObjectMapper mapper) {
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public String run(String systemPrompt, String userPrompt, ProgressListener listener) {
        Path workDir = null;
        Process process = null;
        try {
            workDir = Files.createTempDirectory("crate-claude-");
            var systemFile = Files.writeString(workDir.resolve("system.txt"), systemPrompt, StandardCharsets.UTF_8);
            var stderr = workDir.resolve("stderr.txt");

            var builder = new ProcessBuilder(command(systemFile))
                    .directory(workDir.toFile())
                    .redirectError(stderr.toFile());
            builder.environment().remove("ANTHROPIC_API_KEY"); // usa o login da máquina, nunca uma chave
            process = start(builder);

            var timedOut = new AtomicBoolean();
            var running = process;
            CompletableFuture.delayedExecutor(properties.cliTimeout().toMillis(), TimeUnit.MILLISECONDS).execute(() -> {
                if (running.isAlive()) {
                    timedOut.set(true);
                    running.destroyForcibly();
                }
            });

            try (var stdin = process.getOutputStream()) {
                stdin.write(userPrompt.getBytes(StandardCharsets.UTF_8));
            }
            var reader = new CliStreamReader(listener, mapper);
            try (var out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                out.lines().forEach(reader::accept);
            }
            process.waitFor(30, TimeUnit.SECONDS);

            if (timedOut.get()) {
                throw new DiscoveryFailedException(Reason.UNAVAILABLE, "O Claude Code passou de " + properties.cliTimeout());
            }
            if (!reader.finished()) {
                var detail = tail(stderr);
                log.warn("Claude Code terminou sem resultado (saída {}): {}", exitCode(process), detail);
                throw CliStreamReader.failure(detail);
            }
            return reader.text();
        } catch (IOException e) {
            throw new DiscoveryFailedException(Reason.UNAVAILABLE, "Falha ao conversar com o Claude Code", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DiscoveryFailedException(Reason.UNAVAILABLE, "Pesquisa interrompida", e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            deleteQuietly(workDir);
        }
    }

    List<String> command(Path systemFile) {
        return List.of(properties.cliCommand(), "-p",
                "--output-format", "stream-json", "--verbose",
                "--tools", WEB_TOOLS, "--allowedTools", WEB_TOOLS,
                "--permission-mode", "dontAsk",
                "--strict-mcp-config", "--disable-slash-commands", "--no-session-persistence",
                "--system-prompt-file", systemFile.toString(),
                "--model", properties.model(),
                "--effort", properties.effort());
    }

    private Process start(ProcessBuilder builder) {
        try {
            return builder.start();
        } catch (IOException e) {
            throw new DiscoveryFailedException(Reason.NOT_CONFIGURED,
                    "Claude Code não encontrado (comando '" + properties.cliCommand() + "')", e);
        }
    }

    private static String exitCode(Process process) {
        return process.isAlive() ? "rodando" : String.valueOf(process.exitValue());
    }

    private static String tail(Path file) {
        try {
            var text = Files.readString(file, StandardCharsets.UTF_8).strip();
            return text.length() <= 500 ? text : text.substring(text.length() - 500);
        } catch (IOException | UncheckedIOException e) {
            return "";
        }
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException e) {
            log.debug("Não consegui apagar {}", dir, e);
        }
    }
}
