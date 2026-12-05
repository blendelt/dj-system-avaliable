package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Crate pronto, como o frontend recebe (e devolve ao salvar uma playlist). */
public record CrateDto(
        @Size(max = 300) String title,
        @Size(max = 2000) String summary,
        @NotNull @Size(min = 1, max = 60) List<@Valid @NotNull TrackDto> tracks,
        @Valid FlowDto flow) {
}
