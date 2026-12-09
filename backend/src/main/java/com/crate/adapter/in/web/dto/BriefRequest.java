package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Briefing recebido do frontend. Sem {@code popularity}, vale o mix equilibrado (30/40/30);
 * sem {@code colorJourney} (ou vazia), as cores ficam livres.
 */
public record BriefRequest(
        @Size(max = 10_000) String mood,
        @Size(max = 20) List<@NotBlank @Size(max = 60) String> genres,
        @Size(max = 20) List<@NotBlank @Size(max = 120) String> referenceArtists,
        @Size(max = 20) List<@NotBlank @Size(max = 160) String> referenceTracks,
        @Min(15) @Max(360) int durationMinutes,
        @Min(60) @Max(200) int bpmMin,
        @Min(60) @Max(200) int bpmMax,
        @Valid PopularityMixDto popularity,
        @NotNull @Size(min = 2, max = 12) List<@NotNull @DecimalMin("1") @DecimalMax("10") Double> curve,
        @Size(max = 12) List<@NotNull @Pattern(regexp = "purple|pink|orange|red|aqua|green|blue") String> colorJourney) {

    /** Pesos de faixas conhecidas, medianas e raras (quantidades ou porcentagens). */
    public record PopularityMixDto(
            @Min(0) @Max(100) int known,
            @Min(0) @Max(100) int middle,
            @Min(0) @Max(100) int rare) {
    }
}
