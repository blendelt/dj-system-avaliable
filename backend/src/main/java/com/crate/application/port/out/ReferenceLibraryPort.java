package com.crate.application.port.out;

import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import java.time.Instant;
import java.util.List;

/** Porta de saída: onde a biblioteca de referências fica guardada. Toda consulta é filtrada pelo dono. */
public interface ReferenceLibraryPort {

    /** Em ordem alfabética, sem diferença de maiúsculas. */
    List<SavedReference> findByOwner(UserId owner);

    /** @return false se já existia (mesmo tipo e mesma {@link SavedReference#key()}) */
    boolean add(UserId owner, SavedReference reference, Instant savedAt);

    /** @return false se não existia */
    boolean delete(UserId owner, ReferenceKind kind, String key);

    int countByOwner(UserId owner);
}
