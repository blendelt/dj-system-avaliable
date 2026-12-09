package com.crate.config;

import com.crate.application.playlist.PlaylistService;
import com.crate.application.port.in.GenerateCrateUseCase;
import com.crate.application.port.in.ManagePlaylistsUseCase;
import com.crate.application.port.in.ManageReferencesUseCase;
import com.crate.application.port.in.ReplaceTrackUseCase;
import com.crate.application.port.in.ScoreSetUseCase;
import com.crate.application.port.out.PlaylistRepositoryPort;
import com.crate.application.port.out.ReferenceLibraryPort;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.port.out.UsageLedgerPort;
import com.crate.application.quota.UsageQuota;
import com.crate.application.reference.ReferenceService;
import com.crate.application.service.GenerateCrateService;
import com.crate.application.service.ReplaceTrackService;
import com.crate.application.service.ScoreSetService;
import com.crate.domain.model.UsagePolicy;
import com.crate.domain.service.SlotPlanner;
import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Liga os casos de uso às portas. Domínio e aplicação não conhecem o Spring. */
@Configuration
public class ApplicationConfig {

    @Bean
    SlotPlanner slotPlanner() {
        return new SlotPlanner();
    }

    /**
     * Também atende {@code GetUsageUseCase} (quanto já foi usado hoje). No modo local não há cota:
     * é um usuário só, na própria conta. Com login de várias pessoas vale {@code crate.quota.*}
     * ({@code -1} = sem limite), que protege quem paga a API.
     */
    @Bean
    UsageQuota usageQuota(UsageLedgerPort ledger, QuotaProperties quota, AuthProperties auth) {
        var policy = auth.mode() == AuthProperties.Mode.LOCAL
                ? UsagePolicy.unlimited()
                : new UsagePolicy(quota.cratesPerDay(), quota.replacementsPerDay());
        return new UsageQuota(ledger, policy, Clock.system(quota.zone()));
    }

    @Bean
    GenerateCrateUseCase generateCrateUseCase(TrackDiscoveryPort discovery, SetSequencerPort sequencer,
                                              SlotPlanner planner, UsageQuota quota) {
        return new GenerateCrateService(discovery, sequencer, planner, quota);
    }

    @Bean
    ReplaceTrackUseCase replaceTrackUseCase(TrackDiscoveryPort discovery, UsageQuota quota) {
        return new ReplaceTrackService(discovery, quota);
    }

    @Bean
    ScoreSetUseCase scoreSetUseCase(SetSequencerPort sequencer, SlotPlanner planner) {
        return new ScoreSetService(sequencer, planner);
    }

    @Bean
    ManagePlaylistsUseCase managePlaylistsUseCase(PlaylistRepositoryPort playlists) {
        return new PlaylistService(playlists, Clock.systemUTC());
    }

    @Bean
    ManageReferencesUseCase manageReferencesUseCase(ReferenceLibraryPort library) {
        return new ReferenceService(library, Clock.systemUTC());
    }

    /** Uma thread virtual por pesquisa: elas passam a maior parte do tempo esperando a rede. */
    @Bean(destroyMethod = "shutdownNow")
    ExecutorService discoveryExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
