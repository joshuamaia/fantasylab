package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.ScoringRules;

import java.util.Optional;

public interface ScoringRuleRepositoryPort {
    ScoringRules findCurrent();
    void saveCurrent(ScoringRules rules);
    Optional<ScoringRules> findSnapshot(Long roundId);
    void saveSnapshot(Long roundId, ScoringRules rules);
}
