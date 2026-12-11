package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.SimulationExecution;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SimulationExecutionRepositoryPort {
    Optional<SimulationExecution> findById(Long id);
    Optional<SimulationExecution> findByRound(Long roundId);
    List<SimulationExecution> findByStatus(br.com.fantasylab.domain.enums.SimulationStatus status);
    List<SimulationExecution> findRecent(int limit);

    /** Persists the execution. Fails with a concurrency error when another execution exists for the round. */
    SimulationExecution save(SimulationExecution execution);

    void saveError(Long executionId, Long roundId, String message, Instant occurredAt);
    List<SimulationErrorRecord> findErrors(int limit);

    record SimulationErrorRecord(Long id, Long executionId, Long roundId, String message, Instant occurredAt) {
    }
}
