package com.crate.application.port.in;

import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Track;
import java.time.Duration;
import java.util.List;

/** Reavalia a fluidez de um set na ordem atual (depois de trocar ou tirar faixas). */
public interface ScoreSetUseCase {
    FlowReport score(List<Track> tracks, EnergyCurve curve, Duration setLength);
}
