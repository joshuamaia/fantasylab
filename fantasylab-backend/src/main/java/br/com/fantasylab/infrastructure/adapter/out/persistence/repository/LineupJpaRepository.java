package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.LineupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LineupJpaRepository extends JpaRepository<LineupEntity, Long> {
    Optional<LineupEntity> findByTeamId(Long teamId);
}
