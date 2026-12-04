package com.crate.domain.model;

import java.util.List;

/** Faixas já na ordem de execução, com a avaliação de fluidez. */
public record SequencedSet(List<Track> tracks, FlowReport flow) {
    public SequencedSet {
        tracks = List.copyOf(tracks);
    }
}
