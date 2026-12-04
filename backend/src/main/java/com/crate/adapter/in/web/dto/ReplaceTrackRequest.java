package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Pedido de troca de uma faixa. */
public record ReplaceTrackRequest(
        @NotNull @Valid BriefRequest brief,
        @DecimalMin("0") @DecimalMax("10") double targetEnergy,
        @Valid TrackDto previous,
        @Valid TrackDto next,
        @Size(max = 40) List<@Size(max = 400) String> exclusions) {
}
