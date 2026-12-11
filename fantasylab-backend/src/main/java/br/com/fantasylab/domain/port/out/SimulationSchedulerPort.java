package br.com.fantasylab.domain.port.out;

/** Asynchronous executor of simulation ticks. */
public interface SimulationSchedulerPort {
    void schedule(Long executionId, long tickMillis);
    boolean isScheduled(Long executionId);
    void cancel(Long executionId);
}
