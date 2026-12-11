package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.ScoringRuleSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScoringRuleSnapshotJpaRepository extends JpaRepository<ScoringRuleSnapshotEntity, Long> {
    List<ScoringRuleSnapshotEntity> findByRoundId(Long roundId);
}
