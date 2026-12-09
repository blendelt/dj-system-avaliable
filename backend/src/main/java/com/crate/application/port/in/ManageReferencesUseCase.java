package com.crate.application.port.in;

import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import java.util.List;

/**
 * Biblioteca de referências (artistas e faixas) de cada usuário, para montar sets futuros sem
 * digitar os nomes de novo. Cada um só enxerga a sua. Toda operação devolve a biblioteca inteira,
 * em ordem alfabética.
 */
public interface ManageReferencesUseCase {

    List<SavedReference> list(UserId owner);

    /**
     * Guarda as referências que ainda não estão lá (sem diferença de maiúsculas).
     *
     * @throws com.crate.application.reference.ReferenceLimitReachedException ao passar do limite por usuário
     */
    List<SavedReference> add(UserId owner, ReferenceKind kind, List<String> values);

    /** Tira da biblioteca; se já não estava, não faz nada. */
    List<SavedReference> remove(UserId owner, ReferenceKind kind, String value);
}
