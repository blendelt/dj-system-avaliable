package com.crate.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Faixa como o frontend vê (entrada e saída). {@code popularity}: known, middle ou rare. */
public record TrackDto(
        @NotBlank @Size(max = 160) String artist,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 120) String label,
        Integer releaseYear,
        Integer bpm,
        @Size(max = 4) String key,
        Double energy,
        @Size(max = 600) String rationale,
        @Size(max = 400) String transitionTip,
        @Size(max = 600) String source,
        boolean verified,
        @Pattern(regexp = "known|middle|rare") String popularity) {
}
