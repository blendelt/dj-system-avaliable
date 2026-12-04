package com.crate.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.crate.domain.exception.InvalidBriefException;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.service.SlotPlanner;
import com.crate.support.Fixtures;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnergyCurveAndSlotPlannerTest {

    private final SlotPlanner planner = new SlotPlanner();

    @Test
    void interpolatesBetweenPoints() {
        var curve = new EnergyCurve(List.of(2.0, 6.0, 10.0));
        assertThat(curve.energyAt(0).value()).isEqualTo(2.0);
        assertThat(curve.energyAt(0.25).value()).isCloseTo(4.0, within(1e-9));
        assertThat(curve.energyAt(1).value()).isEqualTo(10.0);
        assertThat(curve.energyAt(7).value()).isEqualTo(10.0);
    }

    @Test
    void rejectsPointsOutOfRange() {
        assertThatThrownBy(() -> new EnergyCurve(List.of(0.5, 4.0))).isInstanceOf(InvalidBriefException.class);
    }

    @Test
    void oneTrackEverySixMinutesWithinLimits() {
        assertThat(planner.trackCountFor(Duration.ofMinutes(120))).isEqualTo(20);
        assertThat(planner.trackCountFor(Duration.ofMinutes(15))).isEqualTo(SlotPlanner.MIN_TRACKS);
        assertThat(planner.trackCountFor(Duration.ofMinutes(360))).isEqualTo(SlotPlanner.MAX_TRACKS);
    }

    @Test
    void slotsFollowTheCurveAndTheClock() {
        var slots = planner.plan(Fixtures.brief(60));

        assertThat(slots).hasSize(10);
        assertThat(slots.getFirst().position()).isEqualTo(1);
        assertThat(slots.getFirst().startsAt()).isEqualTo(Duration.ZERO);
        assertThat(slots.get(1).startsAt()).isEqualTo(Duration.ofMinutes(6));
        assertThat(slots.getLast().targetEnergy().value()).isGreaterThan(slots.getFirst().targetEnergy().value());
    }
}
