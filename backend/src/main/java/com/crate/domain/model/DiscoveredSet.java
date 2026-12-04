package com.crate.domain.model;

import java.util.List;

/** O que a descoberta devolve: faixas candidatas, ainda sem ordenação fina. */
public record DiscoveredSet(String title, String summary, List<Track> tracks) {
    public DiscoveredSet {
        title = title == null || title.isBlank() ? "Seu crate" : title.strip();
        summary = summary == null ? "" : summary.strip();
        tracks = List.copyOf(tracks);
    }
}
