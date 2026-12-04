package com.crate.adapter.in.web.dto;

import java.util.List;

/** Nota de fluidez; {@code available=false} quando o motor de set está fora. */
public record FlowDto(boolean available, int score, List<TransitionDto> transitions) {

    public record TransitionDto(int fromPosition, int toPosition, double harmonicCost, double bpmCost,
                                double energyCost, String quality) {}
}
