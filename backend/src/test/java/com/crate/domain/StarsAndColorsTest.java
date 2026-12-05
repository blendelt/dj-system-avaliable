package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.domain.exception.InvalidBriefException;
import com.crate.domain.exception.InvalidTrackException;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.Energy;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Stars;
import com.crate.domain.model.TrackColor;
import com.crate.domain.service.SlotPlanner;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StarsAndColorsTest {

    private static final List<TrackColor> CRESCENTE = List.of(
            TrackColor.PINK, TrackColor.PURPLE, TrackColor.ORANGE, TrackColor.GREEN, TrackColor.RED, TrackColor.AQUA);

    @Test
    void starsFollowTheSlotEnergy() {
        assertThat(Stars.forEnergy(new Energy(2.5)).value()).isEqualTo(1);
        assertThat(Stars.forEnergy(new Energy(4.5)).value()).isEqualTo(2);
        assertThat(Stars.forEnergy(new Energy(6.5)).value()).isEqualTo(3);
        assertThat(Stars.forEnergy(new Energy(8)).value()).isEqualTo(4);
        assertThat(Stars.forEnergy(new Energy(10)).value()).isEqualTo(4);
        assertThatThrownBy(() -> new Stars(5)).isInstanceOf(InvalidTrackException.class);
        assertThatThrownBy(() -> new Stars(0)).isInstanceOf(InvalidTrackException.class);
    }

    @Test
    void journeySplitsTheSetIntoEqualStretches() {
        var journey = new ColorJourney(CRESCENTE);

        var twelve = java.util.stream.IntStream.rangeClosed(1, 12).mapToObj(p -> journey.colorFor(p, 12).orElseThrow()).toList();
        assertThat(twelve).containsExactly(
                TrackColor.PINK, TrackColor.PINK, TrackColor.PURPLE, TrackColor.PURPLE, TrackColor.ORANGE, TrackColor.ORANGE,
                TrackColor.GREEN, TrackColor.GREEN, TrackColor.RED, TrackColor.RED, TrackColor.AQUA, TrackColor.AQUA);

        var four = java.util.stream.IntStream.rangeClosed(1, 4).mapToObj(p -> journey.colorFor(p, 4).orElseThrow()).toList();
        assertThat(four).containsExactly(TrackColor.PINK, TrackColor.ORANGE, TrackColor.GREEN, TrackColor.AQUA);
    }

    @Test
    void freeJourneyGivesNoColorAndHasALimit() {
        assertThat(ColorJourney.FREE.colorFor(1, 10)).isEmpty();
        assertThat(new ColorJourney(null).isFree()).isTrue();
        assertThatThrownBy(() -> new ColorJourney(Collections.nCopies(13, TrackColor.RED)))
                .isInstanceOf(InvalidBriefException.class);
    }

    @Test
    void plannerPutsTheJourneyColorOnEachSlot() {
        var slots = new SlotPlanner().plan(new EnergyCurve(List.of(3.0, 9.0)), Duration.ofMinutes(36), 6, new ColorJourney(CRESCENTE));

        assertThat(slots).extracting(s -> s.targetColor().orElseThrow()).containsExactlyElementsOf(CRESCENTE);
        assertThat(slots.getFirst().targetStars().value()).isEqualTo(1);
        assertThat(slots.getLast().targetStars().value()).isEqualTo(4);
        assertThat(new Slot(1, Duration.ZERO, new Energy(5)).targetColor()).isEqualTo(Optional.empty());
    }
}
