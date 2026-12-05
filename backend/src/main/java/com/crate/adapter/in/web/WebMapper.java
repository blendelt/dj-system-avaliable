package com.crate.adapter.in.web;

import com.crate.adapter.in.web.dto.BriefRequest;
import com.crate.adapter.in.web.dto.CrateDto;
import com.crate.adapter.in.web.dto.FlowDto;
import com.crate.adapter.in.web.dto.PlaylistDto;
import com.crate.adapter.in.web.dto.ProgressDto;
import com.crate.adapter.in.web.dto.TrackDto;
import com.crate.application.progress.ProgressEvent;
import com.crate.domain.model.BpmRange;
import com.crate.domain.model.Brief;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Energy;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import com.crate.domain.model.Stars;
import com.crate.domain.model.Track;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.TransitionQuality;
import com.crate.domain.model.TransitionReport;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Converte entre o contrato HTTP e o domínio. Nenhuma regra de negócio aqui. */
final class WebMapper {

    Brief toBrief(BriefRequest r) {
        return new Brief(r.mood(), r.genres(), r.referenceArtists(), r.referenceTracks(),
                Duration.ofMinutes(r.durationMinutes()), new BpmRange(r.bpmMin(), r.bpmMax()),
                toMix(r.popularity()), new EnergyCurve(r.curve()), toJourney(r.colorJourney()));
    }

    private static PopularityMix toMix(BriefRequest.PopularityMixDto d) {
        return d == null ? null : new PopularityMix(d.known(), d.middle(), d.rare());
    }

    private static ColorJourney toJourney(List<String> colors) {
        return colors == null ? ColorJourney.FREE
                : new ColorJourney(colors.stream().map(c -> TrackColor.valueOf(c.toUpperCase(Locale.ROOT))).toList());
    }

    /** "purple" → PURPLE; vazio ou desconhecido → ausente. */
    Optional<TrackColor> toColor(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(TrackColor.valueOf(value.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    Optional<Stars> toStars(Integer value) {
        return value == null || value < Stars.MIN || value > Stars.MAX ? Optional.empty() : Optional.of(new Stars(value));
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** "known" → KNOWN; vazio ou desconhecido → ausente. */
    Optional<Popularity> toPopularity(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Popularity.valueOf(value.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    Track toTrack(TrackDto d) {
        return Track.builder(d.artist(), d.title())
                .label(d.label())
                .releaseYear(d.releaseYear())
                .bpm(d.bpm())
                .key(CamelotKey.parse(d.key()).orElse(null))
                .energy(d.energy() == null ? null : Energy.clamped(d.energy()))
                .rationale(d.rationale())
                .transitionTip(d.transitionTip())
                .source(toUri(d.source()))
                .verified(d.verified())
                .popularity(toPopularity(d.popularity()).orElse(null))
                .stars(toStars(d.stars()).orElse(null))
                .color(toColor(d.color()).orElse(null))
                .build();
    }

    BriefRequest toDto(Brief b) {
        var mix = new BriefRequest.PopularityMixDto(b.popularity().known(), b.popularity().middle(), b.popularity().rare());
        return new BriefRequest(b.mood(), b.genres(), b.referenceArtists(), b.referenceTracks(),
                (int) b.setLength().toMinutes(), b.bpmRange().min(), b.bpmRange().max(), mix, b.curve().points(),
                b.colorJourney().colors().stream().map(WebMapper::name).toList());
    }

    Crate toCrate(CrateDto d) {
        return new Crate(d.title(), d.summary(), d.tracks().stream().map(this::toTrack).toList(), toFlow(d.flow()));
    }

    FlowReport toFlow(FlowDto d) {
        if (d == null || !d.available()) {
            return FlowReport.unavailable();
        }
        var transitions = d.transitions() == null ? List.<TransitionReport>of() : d.transitions().stream()
                .map(t -> new TransitionReport(t.fromPosition(), t.toPosition(), t.harmonicCost(), t.bpmCost(),
                        t.energyCost(), TransitionQuality.valueOf(t.quality().toUpperCase(Locale.ROOT))))
                .toList();
        return FlowReport.of(d.score(), transitions);
    }

    PlaylistDto toDto(Playlist p) {
        return new PlaylistDto(p.id().toString(), p.name(), p.createdAt().toEpochMilli(), p.updatedAt().toEpochMilli(),
                toDto(p.brief()), toDto(p.crate()));
    }

    TrackDto toDto(Track t) {
        return new TrackDto(t.artist(), t.title(), t.label().orElse(null), t.releaseYear().orElse(null),
                t.bpm().orElse(null), t.key().map(CamelotKey::notation).orElse(null),
                t.energy().map(Energy::value).orElse(null), t.rationale().orElse(null),
                t.transitionTip().orElse(null), t.source().map(URI::toString).orElse(null), t.verified(),
                t.popularity().map(WebMapper::name).orElse(null),
                t.stars().map(Stars::value).orElse(null), t.color().map(WebMapper::name).orElse(null));
    }

    CrateDto toDto(Crate c) {
        return new CrateDto(c.title(), c.summary(), c.tracks().stream().map(this::toDto).toList(), toDto(c.flow()));
    }

    FlowDto toDto(FlowReport f) {
        var transitions = f.transitions().stream().map(t -> new FlowDto.TransitionDto(t.fromPosition(),
                t.toPosition(), t.harmonicCost(), t.bpmCost(), t.energyCost(),
                t.quality().name().toLowerCase(Locale.ROOT))).toList();
        return new FlowDto(f.available(), f.score(), transitions);
    }

    ProgressDto toDto(ProgressEvent event) {
        return switch (event) {
            case ProgressEvent.Searching s -> new ProgressDto("searching", s.query(), null, null);
            case ProgressEvent.ReadingPage p -> new ProgressDto("reading", null, p.host(), null);
            case ProgressEvent.ResultsFound r -> new ProgressDto("results", null, null, r.count());
            case ProgressEvent.Filtering f -> new ProgressDto("filtering", null, null, null);
            case ProgressEvent.Composing c -> new ProgressDto("composing", null, null, null);
            case ProgressEvent.Sequencing s -> new ProgressDto("sequencing", null, null, null);
        };
    }

    private static URI toUri(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return URI.create(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
