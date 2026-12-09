package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.domain.exception.InvalidBriefException;
import com.crate.domain.model.BpmRange;
import com.crate.domain.model.Brief;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.PopularityMix;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class BriefTest {

    private final EnergyCurve curve = new EnergyCurve(List.of(3.0, 8.0));

    @Test
    void cleansListsAndDefaultsDiscovery() {
        var brief = new Brief("  noite  ", Arrays.asList(" Techno ", "", null, "Techno"), null, List.of(),
                Duration.ofMinutes(60), new BpmRange(125, 132), null, curve);

        assertThat(brief.mood()).isEqualTo("noite");
        assertThat(brief.genres()).containsExactly("Techno");
        assertThat(brief.referenceArtists()).isEmpty();
        assertThat(brief.popularity()).isEqualTo(PopularityMix.BALANCED);
    }

    @Test
    void rejectsSetOutsideLimits() {
        assertThatThrownBy(() -> new Brief("", List.of(), List.of(), List.of(), Duration.ofMinutes(5),
                new BpmRange(120, 124), null, curve)).isInstanceOf(InvalidBriefException.class);
    }

    @Test
    void acceptsLongDescriptionsUpToTheLimit() {
        var longest = "groove ".repeat(Brief.MAX_MOOD_LENGTH / 7) + "x".repeat(Brief.MAX_MOOD_LENGTH % 7);

        assertThat(new Brief(longest, List.of(), List.of(), List.of(), Duration.ofMinutes(60),
                new BpmRange(125, 132), null, curve).mood()).hasSize(Brief.MAX_MOOD_LENGTH);
        assertThat(Brief.MAX_MOOD_LENGTH).isEqualTo(10_000);
        assertThatThrownBy(() -> new Brief(longest + "y", List.of(), List.of(), List.of(), Duration.ofMinutes(60),
                new BpmRange(125, 132), null, curve)).isInstanceOf(InvalidBriefException.class);
    }

    @Test
    void rejectsInvertedBpmRange() {
        assertThatThrownBy(() -> new BpmRange(130, 120)).isInstanceOf(InvalidBriefException.class);
    }
}
