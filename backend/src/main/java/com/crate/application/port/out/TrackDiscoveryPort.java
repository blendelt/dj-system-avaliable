package com.crate.application.port.out;

import com.crate.application.port.in.ReplaceTrackCommand;
import com.crate.application.progress.ProgressListener;
import com.crate.domain.model.Brief;
import com.crate.domain.model.DiscoveredSet;
import com.crate.domain.model.Slot;
import com.crate.domain.model.Track;
import java.util.List;

/**
 * Porta de saída: quem pesquisa faixas no mundo real.
 * A implementação atual usa o Claude com busca na web, mas o núcleo não sabe disso.
 *
 * @throws DiscoveryFailedException quando a descoberta não pode ser concluída
 */
public interface TrackDiscoveryPort {

    DiscoveredSet discoverSet(Brief brief, List<Slot> slots, ProgressListener listener);

    Track discoverReplacement(ReplaceTrackCommand command, ProgressListener listener);
}
