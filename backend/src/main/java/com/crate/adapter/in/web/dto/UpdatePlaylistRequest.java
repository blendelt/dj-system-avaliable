package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/** Renomear e/ou salvar alterações. Campo ausente fica como está. */
public record UpdatePlaylistRequest(
        @Size(max = 120) String name,
        @Valid BriefRequest brief,
        @Valid CrateDto crate) {
}
