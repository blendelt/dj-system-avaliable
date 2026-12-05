package com.crate.application.service;

import com.crate.application.port.in.ScoreSetUseCase;
import com.crate.application.port.out.SequencerUnavailableException;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.domain.model.Brief;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Track;
import com.crate.domain.service.SlotPlanner;
import java.util.List;
import java.util.Objects;

/** Reavalia a fluidez na ordem atual; sem motor de set, devolve "indisponível". */
public final class ScoreSetService implements ScoreSetUseCase {

    private final SetSequencerPort sequencer;
    private final SlotPlanner planner;

    public ScoreSetService(SetSequencerPort sequencer, SlotPlanner planner) {
        this.sequencer = Objects.requireNonNull(sequencer);
        this.planner = Objects.requireNonNull(planner);
    }

    @Override
    public FlowReport score(List<Track> tracks, Brief brief) {
        if (tracks.size() < 2) {
            return FlowReport.unavailable();
        }
        try {
            return sequencer.score(tracks, planner.plan(brief.curve(), brief.setLength(), tracks.size(), brief.colorJourney()));
        } catch (SequencerUnavailableException e) {
            return FlowReport.unavailable();
        }
    }
}
