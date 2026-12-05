package com.crate.adapter.out.persistence;

import com.crate.adapter.out.persistence.PlaylistDocument.BriefDoc;
import com.crate.adapter.out.persistence.PlaylistDocument.FlowDoc;
import com.crate.adapter.out.persistence.PlaylistDocument.TrackDoc;
import com.crate.adapter.out.persistence.PlaylistDocument.TransitionDoc;
import com.crate.application.port.out.PlaylistRepositoryPort;
import com.crate.domain.model.BpmRange;
import com.crate.domain.model.Brief;
import com.crate.domain.model.CamelotKey;
import com.crate.domain.model.ColorJourney;
import com.crate.domain.model.Crate;
import com.crate.domain.model.Energy;
import com.crate.domain.model.EnergyCurve;
import com.crate.domain.model.FlowReport;
import com.crate.domain.model.Playlist;
import com.crate.domain.model.PlaylistId;
import com.crate.domain.model.Popularity;
import com.crate.domain.model.PopularityMix;
import com.crate.domain.model.Stars;
import com.crate.domain.model.Track;
import com.crate.domain.model.TrackColor;
import com.crate.domain.model.TransitionQuality;
import com.crate.domain.model.TransitionReport;
import com.crate.domain.model.UserId;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.ObjectMapper;

/** Playlists em SQL. Toda consulta filtra por {@code user_id}: ninguém lê ou apaga a playlist de outra pessoa. */
public final class JdbcPlaylistRepositoryAdapter implements PlaylistRepositoryPort {

    private static final String COLUMNS = "id, user_id, name, created_at, updated_at, content";
    private static final String UPDATE = """
            UPDATE playlist SET name = :name, track_count = :tracks, duration_minutes = :minutes,
                   updated_at = :updated, content = :content
            WHERE id = :id AND user_id = :user""";
    private static final String INSERT = """
            INSERT INTO playlist (id, user_id, name, track_count, duration_minutes, created_at, updated_at, content)
            VALUES (:id, :user, :name, :tracks, :minutes, :created, :updated, :content)""";

    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    public JdbcPlaylistRepositoryAdapter(JdbcClient jdbc, ObjectMapper mapper) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.mapper = Objects.requireNonNull(mapper);
    }

    @Override
    public void save(Playlist p) {
        var content = mapper.writeValueAsString(toDocument(p));
        var minutes = (int) p.brief().setLength().toMinutes();
        int updated = jdbc.sql(UPDATE)
                .param("id", p.id().toString()).param("user", p.owner().value()).param("name", p.name())
                .param("tracks", p.trackCount()).param("minutes", minutes)
                .param("updated", utc(p)).param("content", content)
                .update();
        if (updated == 0) {
            jdbc.sql(INSERT)
                    .param("id", p.id().toString()).param("user", p.owner().value()).param("name", p.name())
                    .param("tracks", p.trackCount()).param("minutes", minutes)
                    .param("created", p.createdAt().atOffset(ZoneOffset.UTC)).param("updated", utc(p))
                    .param("content", content)
                    .update();
        }
    }

    @Override
    public List<Playlist> findByOwner(UserId owner) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM playlist WHERE user_id = :user ORDER BY updated_at DESC, id")
                .param("user", owner.value())
                .query(this::row)
                .list();
    }

    @Override
    public Optional<Playlist> find(UserId owner, PlaylistId id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM playlist WHERE id = :id AND user_id = :user")
                .param("id", id.toString()).param("user", owner.value())
                .query(this::row)
                .optional();
    }

    @Override
    public boolean delete(UserId owner, PlaylistId id) {
        return jdbc.sql("DELETE FROM playlist WHERE id = :id AND user_id = :user")
                .param("id", id.toString()).param("user", owner.value())
                .update() == 1;
    }

    @Override
    public int countByOwner(UserId owner) {
        return jdbc.sql("SELECT COUNT(*) FROM playlist WHERE user_id = :user")
                .param("user", owner.value())
                .query(Integer.class).single();
    }

    private static OffsetDateTime utc(Playlist p) {
        return p.updatedAt().atOffset(ZoneOffset.UTC);
    }

    private Playlist row(ResultSet rs, int rowNum) throws SQLException {
        var doc = mapper.readValue(rs.getString("content"), PlaylistDocument.class);
        var crate = new Crate(doc.title(), doc.summary(), doc.tracks().stream().map(JdbcPlaylistRepositoryAdapter::toTrack).toList(),
                toFlow(doc.flow()));
        return new Playlist(new PlaylistId(UUID.fromString(rs.getString("id"))), new UserId(rs.getString("user_id")),
                rs.getString("name"), toBrief(doc.brief()), crate,
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }

    // ---- domínio → documento

    private static PlaylistDocument toDocument(Playlist p) {
        var b = p.brief();
        var brief = new BriefDoc(b.mood(), b.genres(), b.referenceArtists(), b.referenceTracks(),
                (int) b.setLength().toMinutes(), b.bpmRange().min(), b.bpmRange().max(),
                b.popularity().known(), b.popularity().middle(), b.popularity().rare(), b.curve().points(),
                b.colorJourney().colors().stream().map(Enum::name).toList());
        var c = p.crate();
        var tracks = c.tracks().stream().map(t -> new TrackDoc(t.artist(), t.title(), t.label().orElse(null),
                t.releaseYear().orElse(null), t.bpm().orElse(null), t.key().map(CamelotKey::notation).orElse(null),
                t.energy().map(Energy::value).orElse(null), t.rationale().orElse(null), t.transitionTip().orElse(null),
                t.source().map(URI::toString).orElse(null), t.verified(),
                t.popularity().map(Enum::name).orElse(null), t.stars().map(Stars::value).orElse(null),
                t.color().map(Enum::name).orElse(null))).toList();
        var flow = new FlowDoc(c.flow().available(), c.flow().score(), c.flow().transitions().stream()
                .map(t -> new TransitionDoc(t.fromPosition(), t.toPosition(), t.harmonicCost(), t.bpmCost(),
                        t.energyCost(), t.quality().name())).toList());
        return new PlaylistDocument(PlaylistDocument.CURRENT_VERSION, brief, c.title(), c.summary(), tracks, flow);
    }

    // ---- documento → domínio

    private static Brief toBrief(BriefDoc d) {
        return new Brief(d.mood(), d.genres(), d.referenceArtists(), d.referenceTracks(),
                Duration.ofMinutes(d.durationMinutes()), new BpmRange(d.bpmMin(), d.bpmMax()),
                new PopularityMix(d.known(), d.middle(), d.rare()), new EnergyCurve(d.curve()),
                d.colorJourney() == null ? ColorJourney.FREE
                        : new ColorJourney(d.colorJourney().stream().map(TrackColor::valueOf).toList()));
    }

    private static Track toTrack(TrackDoc d) {
        return Track.builder(d.artist(), d.title())
                .label(d.label())
                .releaseYear(d.releaseYear())
                .bpm(d.bpm())
                .key(CamelotKey.parse(d.key()).orElse(null))
                .energy(d.energy() == null ? null : Energy.clamped(d.energy()))
                .rationale(d.rationale())
                .transitionTip(d.transitionTip())
                .source(d.source() == null ? null : URI.create(d.source()))
                .verified(d.verified())
                .popularity(d.popularity() == null ? null : Popularity.valueOf(d.popularity().toUpperCase(Locale.ROOT)))
                .stars(d.stars() == null ? null : new Stars(d.stars()))
                .color(d.color() == null ? null : TrackColor.valueOf(d.color()))
                .build();
    }

    private static FlowReport toFlow(FlowDoc d) {
        if (d == null || !d.available()) {
            return FlowReport.unavailable();
        }
        return FlowReport.of(d.score(), d.transitions().stream().map(t -> new TransitionReport(t.fromPosition(),
                t.toPosition(), t.harmonicCost(), t.bpmCost(), t.energyCost(),
                TransitionQuality.valueOf(t.quality()))).toList());
    }
}
