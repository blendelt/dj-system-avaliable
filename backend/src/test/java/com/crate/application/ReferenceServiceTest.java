package com.crate.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.crate.application.reference.ReferenceLimitReachedException;
import com.crate.application.reference.ReferenceService;
import com.crate.domain.exception.InvalidReferenceException;
import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import com.crate.support.Fixtures;
import com.crate.support.InMemoryReferenceLibrary;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReferenceServiceTest {

    private static final UserId OTHER = UserId.of("google", "7");

    private final InMemoryReferenceLibrary library = new InMemoryReferenceLibrary();
    private final ReferenceService service =
            new ReferenceService(library, Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC));

    private static List<String> values(List<SavedReference> references) {
        return references.stream().map(r -> r.kind() + ":" + r.value()).toList();
    }

    @Test
    void addsInAlphabeticalOrderWithoutDuplicatesIgnoringCase() {
        service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("Mind Against", "Âme"));
        var library = service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("  mind   against ", "Innellea", "Innellea"));

        assertThat(values(library)).containsExactly("ARTIST:Innellea", "ARTIST:Mind Against", "ARTIST:Âme");
    }

    @Test
    void sameTextAsArtistAndAsTrackAreDifferentReferences() {
        service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("Tale Of Us"));
        var library = service.add(Fixtures.DJ, ReferenceKind.TRACK, List.of("Tale Of Us – Nova", "Tale Of Us"));

        assertThat(values(library)).containsExactly("ARTIST:Tale Of Us", "TRACK:Tale Of Us", "TRACK:Tale Of Us – Nova");
    }

    @Test
    void removeIgnoresCaseAndIsQuietWhenMissing() {
        service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("Âme", "Innellea"));

        assertThat(values(service.remove(Fixtures.DJ, ReferenceKind.ARTIST, "INNELLEA"))).containsExactly("ARTIST:Âme");
        assertThat(values(service.remove(Fixtures.DJ, ReferenceKind.ARTIST, "nunca salvo"))).containsExactly("ARTIST:Âme");
    }

    @Test
    void eachUserSeesOnlyTheirOwn() {
        service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("Âme"));
        service.add(OTHER, ReferenceKind.ARTIST, List.of("Barac"));

        service.remove(OTHER, ReferenceKind.ARTIST, "Âme");

        assertThat(values(service.list(Fixtures.DJ))).containsExactly("ARTIST:Âme");
        assertThat(values(service.list(OTHER))).containsExactly("ARTIST:Barac");
    }

    @Test
    void invalidValueSavesNothing() {
        assertThatThrownBy(() -> service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("Âme", "x".repeat(121))))
                .isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> service.add(Fixtures.DJ, ReferenceKind.TRACK, List.of("  ")))
                .isInstanceOf(InvalidReferenceException.class);

        assertThat(service.list(Fixtures.DJ)).isEmpty();
    }

    @Test
    void limitCountsOnlyNewReferences() {
        var many = IntStream.range(0, SavedReference.MAX_PER_USER).mapToObj(i -> "Artista " + i).toList();
        service.add(Fixtures.DJ, ReferenceKind.ARTIST, many);

        // repetir o que já está salvo não esbarra no limite
        assertThat(service.add(Fixtures.DJ, ReferenceKind.ARTIST, List.of("artista 1"))).hasSize(SavedReference.MAX_PER_USER);
        assertThatThrownBy(() -> service.add(Fixtures.DJ, ReferenceKind.TRACK, List.of("Barac – Hypnotic")))
                .isInstanceOf(ReferenceLimitReachedException.class);
    }
}
