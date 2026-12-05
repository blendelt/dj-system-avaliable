package com.crate.adapter.out.persistence;

import java.util.List;

/**
 * Campos novos entram como opcionais (ausentes nos documentos antigos), sem mudar a versão.
 * Formato JSON do conteúdo de uma playlist no banco. Independente do contrato HTTP, para que
 * mudar a API não quebre o que já está salvo. {@code version} permite migrar o formato no futuro.
 */
record PlaylistDocument(int version, BriefDoc brief, String title, String summary, List<TrackDoc> tracks, FlowDoc flow) {

    static final int CURRENT_VERSION = 1;

    record BriefDoc(String mood, List<String> genres, List<String> referenceArtists, List<String> referenceTracks,
                    int durationMinutes, int bpmMin, int bpmMax, int known, int middle, int rare, List<Double> curve,
                    List<String> colorJourney) {}

    record TrackDoc(String artist, String title, String label, Integer releaseYear, Integer bpm, String key,
                    Double energy, String rationale, String transitionTip, String source, boolean verified,
                    String popularity, Integer stars, String color) {}

    record FlowDoc(boolean available, int score, List<TransitionDoc> transitions) {}

    record TransitionDoc(int fromPosition, int toPosition, double harmonicCost, double bpmCost, double energyCost,
                         String quality) {}
}
