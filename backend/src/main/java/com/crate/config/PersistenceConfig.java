package com.crate.config;

import com.crate.adapter.out.persistence.JdbcPlaylistRepositoryAdapter;
import com.crate.adapter.out.persistence.JdbcReferenceLibraryAdapter;
import com.crate.adapter.out.persistence.JdbcUsageLedgerAdapter;
import com.crate.application.port.out.PlaylistRepositoryPort;
import com.crate.application.port.out.ReferenceLibraryPort;
import com.crate.application.port.out.UsageLedgerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.ObjectMapper;

/** Banco: H2 em arquivo por padrão; troque CRATE_DB_URL para usar PostgreSQL. O schema vem do Flyway. */
@Configuration
public class PersistenceConfig {

    @Bean
    UsageLedgerPort usageLedgerPort(JdbcClient jdbcClient) {
        return new JdbcUsageLedgerAdapter(jdbcClient);
    }

    @Bean
    PlaylistRepositoryPort playlistRepositoryPort(JdbcClient jdbcClient, ObjectMapper mapper) {
        return new JdbcPlaylistRepositoryAdapter(jdbcClient, mapper);
    }

    @Bean
    ReferenceLibraryPort referenceLibraryPort(JdbcClient jdbcClient) {
        return new JdbcReferenceLibraryAdapter(jdbcClient);
    }
}
