package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.MatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchJpaRepository extends JpaRepository<MatchEntity, Long> {
    List<MatchEntity> findByRoundIdOrderById(Long roundId);
}
