package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Guardar um crate como playlist. Sem nome, vale o título do crate. */
public record CreatePlaylistRequest(
        @Size(max = 120) String name,
        @Valid @NotNull BriefRequest brief,
        @Valid @NotNull CrateDto crate) {
}
