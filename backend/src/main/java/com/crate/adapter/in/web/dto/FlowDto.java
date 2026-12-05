package com.crate.adapter.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Nota de fluidez; {@code available=false} quando o motor de set está fora. */
public record FlowDto(boolean available, @Min(0) @Max(100) int score, @Size(max = 60) List<@Valid TransitionDto> transitions) {

    public record TransitionDto(int fromPosition, int toPosition, double harmonicCost, double bpmCost,
                                double energyCost, @Pattern(regexp = "smooth|ok|rough") String quality) {}
}
