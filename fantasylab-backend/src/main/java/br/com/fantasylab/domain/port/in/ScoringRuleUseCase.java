package br.com.fantasylab.domain.port.in;

import br.com.fantasylab.domain.model.ScoringRule;

import java.util.List;

public interface ScoringRuleUseCase {
    List<Views.ScoringRuleView> current();
    List<Views.ScoringRuleView> snapshot(int roundNumber);
    List<Views.ScoringRuleView> update(List<ScoringRule> rules);
}
