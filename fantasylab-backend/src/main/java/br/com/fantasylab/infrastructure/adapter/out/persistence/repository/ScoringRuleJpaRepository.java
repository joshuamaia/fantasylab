package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.ScoringRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoringRuleJpaRepository extends JpaRepository<ScoringRuleEntity, Long> {
}
