package com.crate.application.reference;

import com.crate.application.port.in.ManageReferencesUseCase;
import com.crate.application.port.out.ReferenceLibraryPort;
import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Casos de uso da biblioteca de referências. As regras do texto ficam em {@link SavedReference}. */
public final class ReferenceService implements ManageReferencesUseCase {

    private final ReferenceLibraryPort library;
    private final Clock clock;

    public ReferenceService(ReferenceLibraryPort library, Clock clock) {
        this.library = Objects.requireNonNull(library);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<SavedReference> list(UserId owner) {
        return library.findByOwner(owner);
    }

    @Override
    public List<SavedReference> add(UserId owner, ReferenceKind kind, List<String> values) {
        Objects.requireNonNull(kind, "kind");
        // valida tudo antes de gravar qualquer coisa; repetidas no mesmo pedido contam uma vez
        var incoming = new LinkedHashMap<String, SavedReference>();
        for (var value : values) {
            var reference = new SavedReference(kind, value);
            incoming.putIfAbsent(reference.key(), reference);
        }
        var existing = library.findByOwner(owner).stream()
                .filter(r -> r.kind() == kind).map(SavedReference::key).collect(Collectors.toSet());
        var fresh = incoming.values().stream().filter(r -> !existing.contains(r.key())).toList();
        if (library.countByOwner(owner) + fresh.size() > SavedReference.MAX_PER_USER) {
            throw new ReferenceLimitReachedException(SavedReference.MAX_PER_USER);
        }
        var now = clock.instant();
        fresh.forEach(reference -> library.add(owner, reference, now));
        return library.findByOwner(owner);
    }

    @Override
    public List<SavedReference> remove(UserId owner, ReferenceKind kind, String value) {
        library.delete(owner, Objects.requireNonNull(kind, "kind"), SavedReference.keyOf(value));
        return library.findByOwner(owner);
    }
}
