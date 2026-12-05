package com.crate.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.port.out.SequencerUnavailableException;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.progress.ProgressEvent;
import com.crate.application.progress.ProgressListener;
import com.crate.application.service.GenerateCrateService;
import com.crate.domain.model.Brief;
import com.crate.domain.model.DiscoveredSet;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.SequencedSet;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import com.crate.domain.service.SlotPlanner;
import com.crate.support.Fixtures;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GenerateCrateServiceTest {

    private final Track a = Fixtures.track("A", "Um", 3, 120, "8A");
    private final Track b = Fixtures.track("B", "Dois", 8, 122, "9A");

    private final TrackDiscoveryPort discovery = new TrackDiscoveryPort() {
        @Override
        public DiscoveredSet discoverSet(Brief brief, List<Slot> slots, ProgressListener listener) {
            listener.on(new ProgressEvent.Searching("melodic house"));
            return new DiscoveredSet("Título", "Resumo", List.of(b, a));
        }

        @Override
        public Track discoverReplacement(ReplaceTrackCommand command, ProgressListener listener) {
            throw new UnsupportedOperationException();
        }
    };

    @Test
    void sequencesDiscoveredTracksAndReportsProgress() {
        var sequencer = new SetSequencerPort() {
            @Override
            public SequencedSet sequence(List<Track> tracks, List<Slot> slots) {
                assertThat(slots).hasSize(tracks.size());
                return new SequencedSet(List.of(a, b), FlowReport.of(91, List.of()));
            }

            @Override
            public FlowReport score(List<Track> tracks, List<Slot> slots) {
                throw new UnsupportedOperationException();
            }
        };
        var events = new ArrayList<ProgressEvent>();

        var crate = new GenerateCrateService(discovery, sequencer, new SlotPlanner(), Fixtures.generousQuota())
                .generate(Fixtures.DJ, Fixtures.brief(60), events::add);

        assertThat(crate.tracks()).containsExactly(a, b);
        assertThat(crate.flow().score()).isEqualTo(91);
        assertThat(events).containsExactly(new ProgressEvent.Searching("melodic house"), new ProgressEvent.Sequencing());
    }

    @Test
    void keepsDiscoveryOrderWhenSequencerIsDown() {
        var downSequencer = new SetSequencerPort() {
            @Override
            public SequencedSet sequence(List<Track> tracks, List<Slot> slots) {
                throw new SequencerUnavailableException("fora do ar", null);
            }

            @Override
            public FlowReport score(List<Track> tracks, List<Slot> slots) {
                throw new SequencerUnavailableException("fora do ar", null);
            }
        };

        var crate = new GenerateCrateService(discovery, downSequencer, new SlotPlanner(), Fixtures.generousQuota())
                .generate(Fixtures.DJ, Fixtures.brief(60), ProgressListener.NONE);

        assertThat(crate.tracks()).containsExactly(b, a);
        assertThat(crate.flow().available()).isFalse();
    }
}
