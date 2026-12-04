package com.crate.application.progress;

/** O que está acontecendo durante a descoberta, para mostrar ao DJ em tempo real. */
public sealed interface ProgressEvent {

    /** Uma busca na web foi feita. */
    record Searching(String query) implements ProgressEvent {}

    /** Uma página foi aberta para conferir dados (só o domínio, sem caminho). */
    record ReadingPage(String host) implements ProgressEvent {}

    /** Uma busca devolveu resultados. */
    record ResultsFound(int count) implements ProgressEvent {}

    /** Os resultados estão sendo filtrados. */
    record Filtering() implements ProgressEvent {}

    /** A seleção está sendo escrita. */
    record Composing() implements ProgressEvent {}

    /** O motor de set está ordenando as faixas. */
    record Sequencing() implements ProgressEvent {}
}
