package com.crate.config;

import com.crate.application.port.in.GenerateCrateUseCase;
import com.crate.application.port.in.ReplaceTrackUseCase;
import com.crate.application.port.in.ScoreSetUseCase;
import com.crate.application.port.out.SetSequencerPort;
import com.crate.application.port.out.TrackDiscoveryPort;
import com.crate.application.service.GenerateCrateService;
import com.crate.application.service.ReplaceTrackService;
import com.crate.application.service.ScoreSetService;
import com.crate.domain.service.SlotPlanner;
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

    @Bean
    GenerateCrateUseCase generateCrateUseCase(TrackDiscoveryPort discovery, SetSequencerPort sequencer, SlotPlanner planner) {
        return new GenerateCrateService(discovery, sequencer, planner);
    }

    @Bean
    ReplaceTrackUseCase replaceTrackUseCase(TrackDiscoveryPort discovery) {
        return new ReplaceTrackService(discovery);
    }

    @Bean
    ScoreSetUseCase scoreSetUseCase(SetSequencerPort sequencer, SlotPlanner planner) {
        return new ScoreSetService(sequencer, planner);
    }

    /** Uma thread virtual por pesquisa: elas passam a maior parte do tempo esperando a rede. */
    @Bean(destroyMethod = "shutdownNow")
    ExecutorService discoveryExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
