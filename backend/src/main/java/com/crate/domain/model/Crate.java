package com.crate.domain.model;

import java.util.List;

/** O resultado final entregue ao DJ. */
public record Crate(String title, String summary, List<Track> tracks, FlowReport flow) {
    public Crate {
        tracks = List.copyOf(tracks);
    }
}
