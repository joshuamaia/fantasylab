package br.com.fantasylab.domain.port.in;

/** Driven by the scheduler: advances a running simulation by one tick. */
public interface SimulationTickUseCase {

    enum TickResult { CONTINUE, DONE }

    TickResult advance(Long executionId);

    void registerFailure(Long executionId, String message, boolean interrupt);

    /** Marks executions left RUNNING by a previous process (crash / restart) as INTERRUPTED. */
    int interruptOrphanExecutions();
}
