package com.crate.application.service;

import com.crate.application.port.in.GenerateCrateUseCase;
import com.crate.application.port.out.SequencerUnavailableException;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.progress.ProgressEvent;
import com.crate.application.progress.ProgressListener;
import com.crate.application.quota.UsageQuota;
import com.crate.domain.model.Brief;
import com.crate.domain.model.Crate;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.SequencedSet;
import com.crate.domain.model.Track;
import com.crate.domain.model.UsageKind;
import com.crate.domain.model.UserId;
import com.crate.domain.service.SlotPlanner;
import java.util.List;
import java.util.Objects;

/**
 * Orquestra: reserva a cota, planeja os slots, pede as faixas à descoberta e entrega ao motor de set.
 * Se o motor estiver fora do ar, o crate sai na ordem sugerida pela descoberta.
 */
public final class GenerateCrateService implements GenerateCrateUseCase {

    private static final System.Logger LOG = System.getLogger(GenerateCrateService.class.getName());

    private final TrackDiscoveryPort discovery;
    private final SetSequencerPort sequencer;
    private final SlotPlanner planner;
    private final UsageQuota quota;

    public GenerateCrateService(TrackDiscoveryPort discovery, SetSequencerPort sequencer, SlotPlanner planner,
                                UsageQuota quota) {
        this.discovery = Objects.requireNonNull(discovery);
        this.sequencer = Objects.requireNonNull(sequencer);
        this.planner = Objects.requireNonNull(planner);
        this.quota = Objects.requireNonNull(quota);
    }

    @Override
    public Crate generate(UserId requester, Brief brief, ProgressListener listener) {
        return quota.consume(requester, UsageKind.CRATE, () -> discoverAndSequence(brief, listener));
    }

    private Crate discoverAndSequence(Brief brief, ProgressListener listener) {
        var discovered = discovery.discoverSet(brief, planner.plan(brief), listener);
        listener.on(new ProgressEvent.Sequencing());
        var sequenced = sequenceOrKeepOrder(brief, discovered.tracks());
        return new Crate(discovered.title(), discovered.summary(), sequenced.tracks(), sequenced.flow());
    }

    private SequencedSet sequenceOrKeepOrder(Brief brief, List<Track> tracks) {
        var slots = planner.plan(brief.curve(), brief.setLength(), tracks.size());
        try {
            return sequencer.sequence(tracks, slots);
        } catch (SequencerUnavailableException e) {
            LOG.log(System.Logger.Level.WARNING, "Motor de set indisponível, mantendo a ordem original: {0}", e.getMessage());
            return new SequencedSet(tracks, FlowReport.unavailable());
        }
    }
}
