package com.crate.application.port.in;

import com.crate.domain.model.Brief;
import com.crate.domain.model.Energy;
import com.crate.domain.model.Track;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Pedido para trocar uma faixa de um slot, respeitando as vizinhas. */
public record ReplaceTrackCommand(
        Brief brief,
        Energy targetEnergy,
        Optional<Track> previous,
        Optional<Track> next,
        List<String> exclusions) {

    public ReplaceTrackCommand {
        Objects.requireNonNull(brief, "brief");
        Objects.requireNonNull(targetEnergy, "targetEnergy");
        previous = previous == null ? Optional.empty() : previous;
        next = next == null ? Optional.empty() : next;
        exclusions = exclusions == null ? List.of() : List.copyOf(exclusions);
    }
}
