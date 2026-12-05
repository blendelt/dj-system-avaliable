package com.crate.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.port.out.DiscoveryFailedException;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.progress.ProgressListener;
import com.crate.application.service.ReplaceTrackService;
import com.crate.domain.model.Brief;
import com.crate.domain.model.DiscoveredSet;
import com.crate.domain.model.Energy;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import com.crate.support.Fixtures;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReplaceTrackServiceTest {

    private static TrackDiscoveryPort returning(Track track) {
        return new TrackDiscoveryPort() {
            @Override
            public DiscoveredSet discoverSet(Brief brief, List<Slot> slots, ProgressListener listener) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Track discoverReplacement(ReplaceTrackCommand command, ProgressListener listener) {
                return track;
            }
        };
    }

    private static ReplaceTrackCommand command(List<String> exclusions) {
        return new ReplaceTrackCommand(Fixtures.brief(60), new Energy(6), Optional.empty(), Optional.empty(), exclusions,
                Optional.empty(), Optional.empty(), Optional.empty());
    }

    @Test
    void returnsNewTrack() {
        var fresh = Fixtures.track("Nova", "Faixa", 6, 121, "8B");
        assertThat(new ReplaceTrackService(returning(fresh), Fixtures.generousQuota())
                .replace(Fixtures.DJ, command(List.of("Velha – Faixa")), ProgressListener.NONE))
                .isSameAs(fresh);
    }

    @Test
    void rejectsRepeatedTrackIgnoringCaseAndPunctuation() {
        var repeated = Fixtures.track("Âme", "Rej", 6, 121, "8B");
        var service = new ReplaceTrackService(returning(repeated), Fixtures.generousQuota());

        assertThatThrownBy(() -> service.replace(Fixtures.DJ, command(List.of("ÂME - rej")), ProgressListener.NONE))
                .isInstanceOf(DiscoveryFailedException.class);
    }
}
