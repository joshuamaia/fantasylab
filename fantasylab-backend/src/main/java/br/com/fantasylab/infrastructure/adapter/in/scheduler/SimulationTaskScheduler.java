package br.com.fantasylab.infrastructure.adapter.in.scheduler;

import br.com.fantasylab.domain.port.in.SimulationTickUseCase;
import br.com.fantasylab.domain.port.out.SimulationSchedulerPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * Drives simulations asynchronously with Spring's {@link TaskScheduler}: one periodic task per
 * execution (never overlapping), started only after the transaction that created it commits.
 * Repeated failures interrupt the simulation, which can then be resumed from the last tick.
 */
@Component
public class SimulationTaskScheduler implements SimulationSchedulerPort {

    static final int MAX_CONSECUTIVE_FAILURES = 3;

    private static final Logger log = LoggerFactory.getLogger(SimulationTaskScheduler.class);

    private final TaskScheduler taskScheduler;
    private final SimulationTickUseCase ticks;
    private final Map<Long, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();
    private final Map<Long, Integer> failures = new ConcurrentHashMap<>();

    public SimulationTaskScheduler(TaskScheduler taskScheduler, SimulationTickUseCase ticks) {
        this.taskScheduler = taskScheduler;
        this.ticks = ticks;
    }

    @Override
    public void schedule(Long executionId, long tickMillis) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    start(executionId, tickMillis);
                }
            });
        } else {
            start(executionId, tickMillis);
        }
    }

    private void start(Long executionId, long tickMillis) {
        failures.remove(executionId);
        tasks.computeIfAbsent(executionId, id -> taskScheduler.scheduleAtFixedRate(() -> tick(id),
                Instant.now().plusMillis(tickMillis), Duration.ofMillis(tickMillis)));
        log.info("Simulation {} scheduled every {} ms", executionId, tickMillis);
    }

    void tick(Long executionId) {
        try {
            SimulationTickUseCase.TickResult result = ticks.advance(executionId);
            failures.remove(executionId);
            if (result == SimulationTickUseCase.TickResult.DONE) {
                cancel(executionId);
                log.info("Simulation {} finished", executionId);
            }
        } catch (OptimisticLockingFailureException e) {
            log.warn("Concurrent update on simulation {}; the tick will be retried", executionId);
        } catch (Exception e) {
            int count = failures.merge(executionId, 1, Integer::sum);
            boolean interrupt = count >= MAX_CONSECUTIVE_FAILURES;
            log.error("Tick of simulation {} failed ({} of {})", executionId, count, MAX_CONSECUTIVE_FAILURES, e);
            try {
                ticks.registerFailure(executionId, e.getClass().getSimpleName() + ": " + e.getMessage(), interrupt);
            } catch (Exception inner) {
                log.error("Could not register failure of simulation {}", executionId, inner);
            }
            if (interrupt) {
                cancel(executionId);
            }
        }
    }

    @Override
    public boolean isScheduled(Long executionId) {
        return tasks.containsKey(executionId);
    }

    @Override
    public void cancel(Long executionId) {
        ScheduledFuture<?> future = tasks.remove(executionId);
        if (future != null) {
            future.cancel(false);
        }
        failures.remove(executionId);
    }
}
