package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.SimulationExecutionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SimulationExecutionJpaRepository extends JpaRepository<SimulationExecutionEntity, Long> {
    Optional<SimulationExecutionEntity> findByRoundId(Long roundId);
    List<SimulationExecutionEntity> findByStatus(SimulationStatus status);
    List<SimulationExecutionEntity> findAllByOrderByIdDesc(Pageable pageable);
}
