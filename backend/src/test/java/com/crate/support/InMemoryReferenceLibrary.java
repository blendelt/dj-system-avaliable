package com.crate.support;

import com.crate.application.port.out.ReferenceLibraryPort;
import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Biblioteca em memória para testar os casos de uso sem banco. */
public final class InMemoryReferenceLibrary implements ReferenceLibraryPort {

    private record Key(UserId owner, ReferenceKind kind, String key) {
    }

    private final Map<Key, SavedReference> rows = new LinkedHashMap<>();

    @Override
    public List<SavedReference> findByOwner(UserId owner) {
        return rows.entrySet().stream().filter(e -> e.getKey().owner().equals(owner)).map(Map.Entry::getValue)
                .sorted(Comparator.comparing(SavedReference::kind).thenComparing(SavedReference::key)).toList();
    }

    @Override
    public boolean add(UserId owner, SavedReference reference, Instant savedAt) {
        return rows.putIfAbsent(new Key(owner, reference.kind(), reference.key()), reference) == null;
    }

    @Override
    public boolean delete(UserId owner, ReferenceKind kind, String key) {
        return rows.remove(new Key(owner, kind, key)) != null;
    }

    @Override
    public int countByOwner(UserId owner) {
        return (int) rows.keySet().stream().filter(k -> k.owner().equals(owner)).count();
    }
}
