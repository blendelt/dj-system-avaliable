package com.crate.application.progress;

/** Recebe eventos de progresso. Implementações não devem lançar exceções. */
@FunctionalInterface
public interface ProgressListener {

    ProgressListener NONE = event -> { };

    void on(ProgressEvent event);
}
