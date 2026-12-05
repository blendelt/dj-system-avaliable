package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Pedido de troca de uma faixa. {@code popularity}, {@code stars} e {@code color} são os do slot (normalmente, os da faixa que sai). */
public record ReplaceTrackRequest(
        @NotNull @Valid BriefRequest brief,
        @DecimalMin("0") @DecimalMax("10") double targetEnergy,
        @Valid TrackDto previous,
        @Valid TrackDto next,
        @Size(max = 40) List<@Size(max = 400) String> exclusions,
        @Pattern(regexp = "known|middle|rare") String popularity,
        @Min(1) @Max(4) Integer stars,
        @Pattern(regexp = "purple|pink|orange|red|aqua|green|blue") String color) {
}
