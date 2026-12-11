package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.ScoringRule;
import br.com.fantasylab.domain.model.ScoringRules;
import br.com.fantasylab.domain.port.in.ScoringRuleUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoringRuleRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Scoring rules can only change while no round is being simulated; each round keeps a snapshot. */
@Service
@Transactional
public class ScoringRuleService implements ScoringRuleUseCase {

    private final ScoringRuleRepositoryPort rules;
    private final ChampionshipRepositoryPort championships;
    private final SimulationExecutionRepositoryPort executions;
    private final TeamContext context;

    public ScoringRuleService(ScoringRuleRepositoryPort rules, ChampionshipRepositoryPort championships,
                              SimulationExecutionRepositoryPort executions, TeamContext context) {
        this.rules = rules;
        this.championships = championships;
        this.executions = executions;
        this.context = context;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.ScoringRuleView> current() {
        return toViews(rules.findCurrent());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.ScoringRuleView> snapshot(int roundNumber) {
        Championship c = context.championship();
        Round round = championships.findRound(c.getId(), roundNumber)
                .orElseThrow(() -> new NotFoundException("Round", roundNumber));
        return toViews(rules.findSnapshot(round.getId())
                .orElseThrow(() -> new NotFoundException("ScoringRuleSnapshot", roundNumber)));
    }

    @Override
    public List<Views.ScoringRuleView> update(List<ScoringRule> changes) {
        Championship c = championships.findCurrentForUpdate().orElseThrow();
        boolean inProgress = championships.findRound(c.getId(), c.getCurrentRound())
                .map(r -> r.getStatus() == RoundStatus.IN_PROGRESS).orElse(false);
        if (inProgress || !executions.findByStatus(SimulationStatus.RUNNING).isEmpty()) {
            throw new BusinessException(ErrorCode.RULES_LOCKED,
                    "Scoring rules cannot be changed while a round is in progress");
        }
        List<ScoringRule> merged = new ArrayList<>(rules.findCurrent().asList());
        for (ScoringRule change : changes) {
            if (!change.eventType().isScoring()) {
                continue;
            }
            merged.removeIf(r -> r.eventType() == change.eventType());
            merged.add(change);
        }
        ScoringRules updated = ScoringRules.of(merged);
        rules.saveCurrent(updated);
        return toViews(updated);
    }

    private List<Views.ScoringRuleView> toViews(ScoringRules r) {
        return r.asList().stream().map(x -> new Views.ScoringRuleView(x.eventType(), x.points())).toList();
    }
}
