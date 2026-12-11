package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.ScoringRules;
import br.com.fantasylab.domain.port.out.LineupSnapshotRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoringRuleRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.ScoringRuleEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.LineupSnapshotJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.ScoringRuleJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.ScoringRuleSnapshotJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Lineup snapshots and scoring rules (current and per-round snapshots). */
@Component
public class SnapshotPersistenceAdapter implements LineupSnapshotRepositoryPort, ScoringRuleRepositoryPort {

    private final LineupSnapshotJpaRepository lineupSnapshots;
    private final ScoringRuleJpaRepository rules;
    private final ScoringRuleSnapshotJpaRepository ruleSnapshots;

    public SnapshotPersistenceAdapter(LineupSnapshotJpaRepository lineupSnapshots, ScoringRuleJpaRepository rules,
                                      ScoringRuleSnapshotJpaRepository ruleSnapshots) {
        this.lineupSnapshots = lineupSnapshots;
        this.rules = rules;
        this.ruleSnapshots = ruleSnapshots;
    }

    @Override
    public List<LineupSnapshot> findByRound(Long roundId) {
        return lineupSnapshots.findByRoundIdOrderById(roundId).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public Optional<LineupSnapshot> findByRoundAndTeam(Long roundId, Long teamId) {
        return lineupSnapshots.findByRoundIdAndTeamId(roundId, teamId).map(EntityMapper::toDomain);
    }

    @Override
    public List<LineupSnapshot> findByTeam(Long teamId) {
        return lineupSnapshots.findByTeamIdOrderByRoundId(teamId).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public boolean exists(Long roundId, Long teamId) {
        return lineupSnapshots.existsByRoundIdAndTeamId(roundId, teamId);
    }

    @Override
    public LineupSnapshot save(LineupSnapshot snapshot) {
        return EntityMapper.toDomain(lineupSnapshots.saveAndFlush(EntityMapper.newEntity(snapshot)));
    }

    @Override
    public ScoringRules findCurrent() {
        return ScoringRules.of(rules.findAll().stream().map(EntityMapper::toDomain).toList());
    }

    @Override
    public void saveCurrent(ScoringRules current) {
        Map<br.com.fantasylab.domain.enums.EventType, ScoringRuleEntity> existing = rules.findAll().stream()
                .collect(Collectors.toMap(EntityMapper::eventType, Function.identity()));
        current.asList().forEach(rule -> {
            ScoringRuleEntity entity = existing.get(rule.eventType());
            if (entity == null) {
                rules.save(EntityMapper.newRule(rule));
            } else {
                EntityMapper.updateRule(entity, rule.points());
            }
        });
        rules.flush();
    }

    @Override
    public Optional<ScoringRules> findSnapshot(Long roundId) {
        var list = ruleSnapshots.findByRoundId(roundId);
        if (list.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ScoringRules.of(list.stream().map(EntityMapper::toDomain).toList()));
    }

    @Override
    public void saveSnapshot(Long roundId, ScoringRules snapshot) {
        ruleSnapshots.saveAllAndFlush(snapshot.asList().stream().map(r -> EntityMapper.newSnapshot(roundId, r)).toList());
    }
}
