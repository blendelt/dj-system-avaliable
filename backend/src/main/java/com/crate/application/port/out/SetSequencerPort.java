package com.crate.application.port.out;

import com.crate.domain.model.FlowReport;
import com.crate.domain.model.SequencedSet;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import java.util.List;

/**
 * Porta de saída: quem ordena o set (curva de energia + mixagem harmônica + BPM).
 *
 * @throws SequencerUnavailableException quando o motor não responde
 */
public interface SetSequencerPort {

    /** Reordena as faixas para encaixar nos slots; {@code tracks.size() == slots.size()}. */
    SequencedSet sequence(List<Track> tracks, List<Slot> slots);

    /** Avalia a ordem atual, sem mudar nada. */
    FlowReport score(List<Track> tracks, List<Slot> slots);
}
