package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.SimulationErrorEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SimulationErrorJpaRepository extends JpaRepository<SimulationErrorEntity, Long> {
    List<SimulationErrorEntity> findAllByOrderByIdDesc(Pageable pageable);
}
