package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.SimulationExecutionEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.SimulationErrorJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.SimulationExecutionJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class SimulationExecutionPersistenceAdapter implements SimulationExecutionRepositoryPort {

    private final SimulationExecutionJpaRepository executions;
    private final SimulationErrorJpaRepository errors;

    public SimulationExecutionPersistenceAdapter(SimulationExecutionJpaRepository executions,
                                                 SimulationErrorJpaRepository errors) {
        this.executions = executions;
        this.errors = errors;
    }

    @Override
    public Optional<SimulationExecution> findById(Long id) {
        return executions.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<SimulationExecution> findByRound(Long roundId) {
        return executions.findByRoundId(roundId).map(EntityMapper::toDomain);
    }

    @Override
    public List<SimulationExecution> findByStatus(SimulationStatus status) {
        return executions.findByStatus(status).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public List<SimulationExecution> findRecent(int limit) {
        return executions.findAllByOrderByIdDesc(PageRequest.of(0, limit)).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public SimulationExecution save(SimulationExecution execution) {
        SimulationExecutionEntity entity = execution.getId() == null ? new SimulationExecutionEntity()
                : executions.findById(execution.getId()).orElseThrow();
        return EntityMapper.toDomain(executions.saveAndFlush(EntityMapper.copy(execution, entity)));
    }

    @Override
    public void saveError(Long executionId, Long roundId, String message, Instant occurredAt) {
        errors.save(EntityMapper.newError(executionId, roundId, message, occurredAt));
    }

    @Override
    public List<SimulationErrorRecord> findErrors(int limit) {
        return errors.findAllByOrderByIdDesc(PageRequest.of(0, limit)).stream().map(EntityMapper::toDomain).toList();
    }
}
