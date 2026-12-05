package com.crate.support;

import com.crate.application.quota.UsageQuota;
import com.crate.domain.model.BpmRange;
import com.crate.domain.model.Brief;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Energy;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import com.crate.domain.model.Stars;
import com.crate.domain.model.Track;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.TransitionQuality;
import com.crate.domain.model.TransitionReport;
import com.crate.domain.model.UsagePolicy;
import com.crate.domain.model.UserId;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

/** Dados de teste reutilizáveis. */
public final class Fixtures {

    private Fixtures() {
    }

    public static Brief brief(int minutes) {
        return new Brief("pôr do sol, nostálgico", List.of("Melodic House"), List.of("Âme"), List.of(),
                Duration.ofMinutes(minutes), new BpmRange(118, 124), new PopularityMix(10, 30, 60),
                new EnergyCurve(List.of(3.0, 5.0, 8.0)));
    }

    public static final UserId DJ = UserId.of("github", "42");

    /** Cota folgada, para testes que não são sobre cota. */
    public static UsageQuota generousQuota() {
        return new UsageQuota(new InMemoryUsageLedger(), new UsagePolicy(100, 100), Clock.systemUTC());
    }

    /** Crate com duas faixas completas (tom, energia, fonte, popularidade) e fluidez calculada. */
    public static Crate crate() {
        var first = track("Âme", "Rej", 5, 122, "8A").toBuilder()
                .label("Innervisions").releaseYear(2005).rationale("abre o set").transitionTip("blend longo")
                .source(URI.create("https://www.beatport.com/track/rej/1")).verified(true)
                .popularity(Popularity.KNOWN).stars(new Stars(2)).color(TrackColor.PURPLE).build();
        var second = track("Barac", "Hypnotic Grayscale", 6, 124, "9A").toBuilder()
                .popularity(Popularity.RARE).build();
        var flow = FlowReport.of(81, List.of(new TransitionReport(1, 2, 0.1, 0.2, 0.3, TransitionQuality.SMOOTH)));
        return new Crate("Galpão 4AM", "hipnótico", List.of(first, second), flow);
    }

    public static Track track(String artist, String title, double energy, int bpm, String key) {
        return Track.builder(artist, title)
                .energy(new Energy(energy))
                .bpm(bpm)
                .key(CamelotKey.parse(key).orElseThrow())
                .build();
    }
}
