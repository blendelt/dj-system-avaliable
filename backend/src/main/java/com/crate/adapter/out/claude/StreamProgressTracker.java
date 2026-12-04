package com.crate.adapter.out.claude;

import com.anthropic.models.messages.RawMessageStreamEvent;
import com.anthropic.models.messages.ServerToolUseBlock;
import com.crate.application.progress.ProgressEvent;
import com.crate.application.progress.ProgressListener;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Traduz os eventos de streaming do Claude em eventos de progresso do domínio. */
final class StreamProgressTracker {

    private record PendingTool(ServerToolUseBlock.Name name, StringBuilder json) {}

    private final ProgressListener listener;
    private final ObjectMapper mapper;
    private final Map<Long, PendingTool> pending = new HashMap<>();
    private boolean composing;

    StreamProgressTracker(ProgressListener listener, ObjectMapper mapper) {
        this.listener = listener;
        this.mapper = mapper;
    }

    void accept(RawMessageStreamEvent event) {
        event.contentBlockStart().ifPresent(start -> {
            var block = start.contentBlock();
            block.serverToolUse().ifPresent(tool -> pending.put(start.index(), new PendingTool(tool.name(), new StringBuilder())));
            block.webSearchToolResult().ifPresent(result -> result.content().resultBlocks()
                    .ifPresent(list -> listener.on(new ProgressEvent.ResultsFound(list.size()))));
            block.text().ifPresent(text -> {
                if (!composing) {
                    composing = true;
                    listener.on(new ProgressEvent.Composing());
                }
            });
        });
        event.contentBlockDelta().ifPresent(delta -> delta.delta().inputJson().ifPresent(json -> {
            var tool = pending.get(delta.index());
            if (tool != null) {
                tool.json().append(json.partialJson());
            }
        }));
        event.contentBlockStop().ifPresent(stop -> {
            var tool = pending.remove(stop.index());
            if (tool != null) {
                listener.on(toEvent(tool));
            }
        });
    }

    private ProgressEvent toEvent(PendingTool tool) {
        if (ServerToolUseBlock.Name.WEB_SEARCH.equals(tool.name())) {
            return new ProgressEvent.Searching(field(tool, "query"));
        }
        if (ServerToolUseBlock.Name.WEB_FETCH.equals(tool.name())) {
            return new ProgressEvent.ReadingPage(host(field(tool, "url")));
        }
        return new ProgressEvent.Filtering();
    }

    private String field(PendingTool tool, String name) {
        if (tool.json().isEmpty()) {
            return "";
        }
        try {
            return mapper.readTree(tool.json().toString()).path(name).asString("");
        } catch (JacksonException e) {
            return "";
        }
    }

    private static String host(String url) {
        try {
            var host = URI.create(url).getHost();
            return host == null ? "" : host.replaceFirst("^www\\.", "");
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
