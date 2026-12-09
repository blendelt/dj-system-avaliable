package com.crate.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Guardar ou tirar referências da biblioteca.
 *
 * @param kind   "artist" ou "track"
 * @param values os textos, como aparecem no briefing
 */
public record ReferenceChangeRequest(
        @NotBlank String kind,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 160) String> values) {
}
