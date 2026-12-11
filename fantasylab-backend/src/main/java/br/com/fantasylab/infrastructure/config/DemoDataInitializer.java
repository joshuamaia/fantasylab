package br.com.fantasylab.infrastructure.config;

import br.com.fantasylab.application.usecase.seed.DemoDataService;
import br.com.fantasylab.domain.port.in.SimulationTickUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * On startup: marks simulations orphaned by a previous crash as INTERRUPTED (resumable by an
 * admin) and loads the demo data when the database is empty (idempotent).
 */
@Component
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final DemoDataService demoDataService;
    private final SimulationTickUseCase ticks;
    private final boolean enabled;

    public DemoDataInitializer(DemoDataService demoDataService, SimulationTickUseCase ticks,
                               @Value("${fantasylab.seed.enabled:true}") boolean enabled) {
        this.demoDataService = demoDataService;
        this.ticks = ticks;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        int interrupted = ticks.interruptOrphanExecutions();
        if (interrupted > 0) {
            log.warn("{} simulation(s) marked as INTERRUPTED and available for resumption", interrupted);
        }
        if (enabled) {
            demoDataService.seedIfEmpty();
        }
    }
}
