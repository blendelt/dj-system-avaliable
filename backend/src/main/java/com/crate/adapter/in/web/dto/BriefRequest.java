package com.crate.adapter.in.web.dto;

import com.crate.domain.model.DiscoveryLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Briefing recebido do frontend. */
public record BriefRequest(
        @Size(max = 2000) String mood,
        @Size(max = 20) List<@NotBlank @Size(max = 60) String> genres,
        @Size(max = 20) List<@NotBlank @Size(max = 120) String> referenceArtists,
        @Size(max = 20) List<@NotBlank @Size(max = 160) String> referenceTracks,
        @Min(15) @Max(360) int durationMinutes,
        @Min(60) @Max(200) int bpmMin,
        @Min(60) @Max(200) int bpmMax,
        DiscoveryLevel discovery,
        @NotNull @Size(min = 2, max = 12) List<@NotNull @DecimalMin("1") @DecimalMax("10") Double> curve) {
}
