package com.crate.support;

import com.crate.domain.model.BpmRange;
import com.crate.domain.model.Brief;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.DiscoveryLevel;
import com.crate.domain.model.Energy;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.Track;
import java.time.Duration;
import java.util.List;

/** Dados de teste reutilizáveis. */
public final class Fixtures {

    private Fixtures() {
    }

    public static Brief brief(int minutes) {
        return new Brief("pôr do sol, nostálgico", List.of("Melodic House"), List.of("Âme"), List.of(),
                Duration.ofMinutes(minutes), new BpmRange(118, 124), DiscoveryLevel.BALANCED,
                new EnergyCurve(List.of(3.0, 5.0, 8.0)));
    }

    public static Track track(String artist, String title, double energy, int bpm, String key) {
        return Track.builder(artist, title)
                .energy(new Energy(energy))
                .bpm(bpm)
                .key(CamelotKey.parse(key).orElseThrow())
                .build();
    }
}
