package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.CurrentUsers;
import com.crate.adapter.in.web.dto.BriefRequest;
import com.crate.adapter.in.web.dto.FlowDto;
import com.crate.adapter.in.web.dto.ReplaceTrackRequest;
import com.crate.adapter.in.web.dto.ScoreRequest;
import com.crate.application.port.in.GenerateCrateUseCase;
import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.port.in.ReplaceTrackUseCase;
import com.crate.application.port.in.ScoreSetUseCase;
import com.crate.domain.model.Energy;
import jakarta.validation.Valid;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** API HTTP do Crate. Só traduz HTTP ↔ casos de uso. Todas as rotas exigem login. */
@RestController
@RequestMapping("/api/crates")
public class CrateController {

    private final GenerateCrateUseCase generateCrate;
    private final ReplaceTrackUseCase replaceTrack;
    private final ScoreSetUseCase scoreSet;
    private final WebMapper mapper = new WebMapper();
    private final SseStreamer streamer;

    public CrateController(GenerateCrateUseCase generateCrate, ReplaceTrackUseCase replaceTrack,
                           ScoreSetUseCase scoreSet, ExecutorService discoveryExecutor) {
        this.generateCrate = generateCrate;
        this.replaceTrack = replaceTrack;
        this.scoreSet = scoreSet;
        this.streamer = new SseStreamer(discoveryExecutor, mapper);
    }

    /** Gera um crate. Resposta em SSE: progress* → done | error. */
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generate(@Valid @RequestBody BriefRequest request, Authentication authentication) {
        var requester = CurrentUsers.require(authentication).id();
        var brief = mapper.toBrief(request);
        return streamer.stream(listener -> mapper.toDto(generateCrate.generate(requester, brief, listener)));
    }

    /** Troca uma faixa. Resposta em SSE: progress* → done | error. */
    @PostMapping(path = "/replacement", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter replace(@Valid @RequestBody ReplaceTrackRequest request, Authentication authentication) {
        var requester = CurrentUsers.require(authentication).id();
        var command = new ReplaceTrackCommand(
                mapper.toBrief(request.brief()),
                Energy.clamped(request.targetEnergy()),
                Optional.ofNullable(request.previous()).map(mapper::toTrack),
                Optional.ofNullable(request.next()).map(mapper::toTrack),
                request.exclusions(),
                mapper.toPopularity(request.popularity()),
                mapper.toStars(request.stars()),
                mapper.toColor(request.color()));
        return streamer.stream(listener -> mapper.toDto(replaceTrack.replace(requester, command, listener)));
    }

    /** Reavalia a fluidez do set na ordem atual. */
    @PostMapping(path = "/flow", produces = MediaType.APPLICATION_JSON_VALUE)
    public FlowDto score(@Valid @RequestBody ScoreRequest request) {
        var brief = mapper.toBrief(request.brief());
        var tracks = request.tracks().stream().map(mapper::toTrack).toList();
        return mapper.toDto(scoreSet.score(tracks, brief));
    }
}
