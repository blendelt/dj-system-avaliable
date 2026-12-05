package com.crate.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cota diária por usuário, só com login OAuth (no modo local não há cota). {@code -1} = sem limite,
 * {@code 0} = desligado. O dia vira à meia-noite no fuso {@code zone}.
 */
@ConfigurationProperties("crate.quota")
public record QuotaProperties(Integer cratesPerDay, Integer replacementsPerDay, ZoneId zone) {

    public QuotaProperties {
        cratesPerDay = cratesPerDay == null ? 3 : cratesPerDay;
        replacementsPerDay = replacementsPerDay == null ? 20 : replacementsPerDay;
        zone = zone == null ? ZoneId.of("America/Sao_Paulo") : zone;
    }
}
