package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.FantasyTeamEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FantasyTeamJpaRepository extends JpaRepository<FantasyTeamEntity, Long> {
    Optional<FantasyTeamEntity> findByUserId(Long userId);
}
