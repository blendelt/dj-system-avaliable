package com.crate.adapter.out.sequencer;

import java.util.List;

/** Formato JSON trocado com o motor de set (contrato HTTP, isolado do domínio). */
final class SequencerContract {

    private SequencerContract() {
    }

    record TrackFeatures(Double energy, Integer bpm, String key, String color) {}

    /** {@code targetColors} só vai quando o DJ pediu uma jornada de cores (senão, null). */
    record SetRequest(List<TrackFeatures> tracks, List<Double> targetEnergies, List<String> targetColors) {}

    record Transition(int fromPosition, int toPosition, double harmonicCost, double bpmCost, double energyCost, String quality) {}

    record Flow(int score, List<Transition> transitions) {}

    record SequenceResponse(List<Integer> order, Flow flow) {}
}
