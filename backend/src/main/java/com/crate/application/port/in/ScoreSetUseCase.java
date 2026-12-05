package com.crate.application.port.in;

import com.crate.domain.model.Brief;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Track;
import java.util.List;

/** Reavalia a fluidez de um set na ordem atual (depois de trocar ou tirar faixas). */
public interface ScoreSetUseCase {
    /** Usa do briefing a curva, a duração e a jornada de cores. */
    FlowReport score(List<Track> tracks, Brief brief);
}
