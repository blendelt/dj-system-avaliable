package com.crate.domain.model;

import com.crate.domain.exception.InvalidTrackException;
import java.net.URI;
import java.util.Optional;

/**
 * Uma faixa sugerida. Artista e título são obrigatórios; os metadados podem faltar
 * (nem toda loja publica BPM e tom), por isso são expostos como {@link Optional}.
 */
public final class Track {

    private final String artist;
    private final String title;
    private final String label;
    private final Integer releaseYear;
    private final Integer bpm;
    private final CamelotKey key;
    private final Energy energy;
    private final String rationale;
    private final String transitionTip;
    private final URI source;
    private final boolean verified;
    private final Popularity popularity;
    private final Stars stars;
    private final TrackColor color;

    private Track(Builder b) {
        if (isBlank(b.artist) || isBlank(b.title)) {
            throw new InvalidTrackException("Faixa sem artista ou título");
        }
        this.artist = b.artist.strip();
        this.title = b.title.strip();
        this.label = blankToNull(b.label);
        this.releaseYear = b.releaseYear;
        this.bpm = b.bpm;
        this.key = b.key;
        this.energy = b.energy;
        this.rationale = blankToNull(b.rationale);
        this.transitionTip = blankToNull(b.transitionTip);
        this.source = b.source != null && "https".equalsIgnoreCase(b.source.getScheme()) ? b.source : null;
        this.verified = b.verified && this.source != null;
        this.popularity = b.popularity;
        this.stars = b.stars;
        this.color = b.color;
    }

    public static Builder builder(String artist, String title) {
        return new Builder(artist, title);
    }

    public String artist() { return artist; }
    public String title() { return title; }
    public Optional<String> label() { return Optional.ofNullable(label); }
    public Optional<Integer> releaseYear() { return Optional.ofNullable(releaseYear); }
    public Optional<Integer> bpm() { return Optional.ofNullable(bpm); }
    public Optional<CamelotKey> key() { return Optional.ofNullable(key); }
    public Optional<Energy> energy() { return Optional.ofNullable(energy); }
    public Optional<String> rationale() { return Optional.ofNullable(rationale); }
    public Optional<String> transitionTip() { return Optional.ofNullable(transitionTip); }
    /** Página (sempre https) onde a faixa foi confirmada. */
    public Optional<URI> source() { return Optional.ofNullable(source); }
    public Optional<Popularity> popularity() { return Optional.ofNullable(popularity); }

    /** Energia e momento do set (1–4). */
    public Optional<Stars> stars() { return Optional.ofNullable(stars); }

    /** Atmosfera da faixa. */
    public Optional<TrackColor> color() { return Optional.ofNullable(color); }
    /** Só é verdadeiro quando existe uma fonte que comprove a faixa. */
    public boolean verified() { return verified; }

    /** "Artista – Título", usado para evitar repetições. */
    public String displayName() {
        return artist + " – " + title;
    }

    public Builder toBuilder() {
        return new Builder(artist, title).label(label).releaseYear(releaseYear).bpm(bpm).key(key).energy(energy)
                .rationale(rationale).transitionTip(transitionTip).source(source).verified(verified)
                .popularity(popularity).stars(stars).color(color);
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String blankToNull(String s) { return isBlank(s) ? null : s.strip(); }

    @Override
    public String toString() { return displayName(); }

    public static final class Builder {
        private final String artist;
        private final String title;
        private String label;
        private Integer releaseYear;
        private Integer bpm;
        private CamelotKey key;
        private Energy energy;
        private String rationale;
        private String transitionTip;
        private URI source;
        private boolean verified;
        private Popularity popularity;
        private Stars stars;
        private TrackColor color;

        private Builder(String artist, String title) {
            this.artist = artist;
            this.title = title;
        }

        public Builder label(String v) { this.label = v; return this; }
        public Builder releaseYear(Integer v) { this.releaseYear = v; return this; }
        public Builder bpm(Integer v) { this.bpm = v; return this; }
        public Builder key(CamelotKey v) { this.key = v; return this; }
        public Builder energy(Energy v) { this.energy = v; return this; }
        public Builder rationale(String v) { this.rationale = v; return this; }
        public Builder transitionTip(String v) { this.transitionTip = v; return this; }
        public Builder source(URI v) { this.source = v; return this; }
        public Builder verified(boolean v) { this.verified = v; return this; }
        public Builder popularity(Popularity v) { this.popularity = v; return this; }
        public Builder stars(Stars v) { this.stars = v; return this; }
        public Builder color(TrackColor v) { this.color = v; return this; }
        public Track build() { return new Track(this); }
    }
}
