package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Pedido para reavaliar a fluidez de um set na ordem atual. */
public record ScoreRequest(
        @NotNull @Valid BriefRequest brief,
        @NotNull @Size(max = 40) List<@Valid TrackDto> tracks) {
}
