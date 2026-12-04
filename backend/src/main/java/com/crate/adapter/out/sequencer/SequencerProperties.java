package com.crate.adapter.out.sequencer;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Onde está o motor de set em Python ({@code crate.sequencer.*}). */
@ConfigurationProperties("crate.sequencer")
public record SequencerProperties(URI baseUrl, Duration timeout) {
    public SequencerProperties {
        baseUrl = baseUrl == null ? URI.create("http://localhost:8000") : baseUrl;
        timeout = timeout == null ? Duration.ofSeconds(10) : timeout;
    }
}
