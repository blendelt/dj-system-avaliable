package com.crate.adapter.out.sequencer;

import com.crate.adapter.out.sequencer.SequencerContract.Flow;
import com.crate.adapter.out.sequencer.SequencerContract.SequenceResponse;
import com.crate.adapter.out.sequencer.SequencerContract.SetRequest;
import com.crate.adapter.out.sequencer.SequencerContract.TrackFeatures;
import com.crate.application.port.out.SequencerUnavailableException;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.Energy;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.SequencedSet;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.TransitionQuality;
import com.crate.domain.model.TransitionReport;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Fala com o motor de set (serviço Python) por HTTP. */
public final class HttpSetSequencerAdapter implements SetSequencerPort {

    private final RestClient http;

    public HttpSetSequencerAdapter(RestClient http) {
        this.http = http;
    }

    @Override
    public SequencedSet sequence(List<Track> tracks, List<Slot> slots) {
        var response = post("/v1/sequence", request(tracks, slots), SequenceResponse.class);
        if (response == null || !isPermutation(response.order(), tracks.size())) {
            throw new SequencerUnavailableException("Ordem inválida devolvida pelo motor de set", null);
        }
        var ordered = response.order().stream().map(tracks::get).toList();
        return new SequencedSet(ordered, toReport(response.flow()));
    }

    @Override
    public FlowReport score(List<Track> tracks, List<Slot> slots) {
        return toReport(post("/v1/score", request(tracks, slots), Flow.class));
    }

    private <T> T post(String path, SetRequest body, Class<T> type) {
        try {
            return http.post().uri(path).body(body).retrieve().body(type);
        } catch (RestClientException e) {
            throw new SequencerUnavailableException("Motor de set não respondeu: " + e.getMessage(), e);
        }
    }

    private static SetRequest request(List<Track> tracks, List<Slot> slots) {
        if (tracks.size() != slots.size()) {
            throw new IllegalArgumentException("Uma faixa por slot");
        }
        var features = tracks.stream().map(t -> new TrackFeatures(
                t.energy().map(Energy::value).orElse(null),
                t.bpm().orElse(null),
                t.key().map(CamelotKey::notation).orElse(null),
                t.color().map(HttpSetSequencerAdapter::colorName).orElse(null))).toList();
        var targets = slots.stream().map(s -> s.targetEnergy().value()).toList();
        var colors = slots.stream().anyMatch(s -> s.targetColor().isPresent())
                ? slots.stream().map(s -> s.targetColor().map(HttpSetSequencerAdapter::colorName).orElse(null)).toList()
                : null;
        return new SetRequest(features, targets, colors);
    }

    private static String colorName(TrackColor color) {
        return color.name().toLowerCase(Locale.ROOT);
    }

    private static boolean isPermutation(List<Integer> order, int size) {
        if (order == null || order.size() != size) {
            return false;
        }
        var seen = new HashSet<Integer>();
        return order.stream().allMatch(i -> i != null && i >= 0 && i < size && seen.add(i));
    }

    private static FlowReport toReport(Flow flow) {
        if (flow == null || flow.transitions() == null) {
            throw new SequencerUnavailableException("Resposta sem avaliação de fluidez", null);
        }
        var transitions = flow.transitions().stream().map(t -> new TransitionReport(
                t.fromPosition(), t.toPosition(), t.harmonicCost(), t.bpmCost(), t.energyCost(),
                quality(t.quality()))).toList();
        return FlowReport.of(Math.max(0, Math.min(100, flow.score())), transitions);
    }

    private static TransitionQuality quality(String raw) {
        try {
            return TransitionQuality.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return TransitionQuality.OK;
        }
    }
}
