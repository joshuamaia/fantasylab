package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Fixture;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.ChampionshipEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.MatchEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.RoundEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.ChampionshipJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.MatchJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.RoundJpaRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class ChampionshipPersistenceAdapter implements ChampionshipRepositoryPort {

    private final ChampionshipJpaRepository championships;
    private final RoundJpaRepository rounds;
    private final MatchJpaRepository matches;

    public ChampionshipPersistenceAdapter(ChampionshipJpaRepository championships, RoundJpaRepository rounds,
                                          MatchJpaRepository matches) {
        this.championships = championships;
        this.rounds = rounds;
        this.matches = matches;
    }

    @Override
    public Optional<Championship> findCurrent() {
        return championships.findTopByOrderByIdDesc().map(EntityMapper::toDomain);
    }

    @Override
    public Optional<Championship> findCurrentForUpdate() {
        return championships.findFirstByOrderByIdDesc().map(EntityMapper::toDomain);
    }

    @Override
    public Championship save(Championship championship) {
        ChampionshipEntity entity = championship.getId() == null ? new ChampionshipEntity()
                : championships.findById(championship.getId()).orElseThrow();
        return EntityMapper.toDomain(championships.saveAndFlush(EntityMapper.copy(championship, entity)));
    }

    @Override
    public Championship create(Championship championship, List<Fixture> fixtures) {
        Championship saved = save(championship);
        Map<Integer, Long> roundIds = new HashMap<>();
        for (int n = 1; n <= saved.getTotalRounds(); n++) {
            Round round = new Round(null, saved.getId(), n, n == saved.getCurrentRound() ? RoundStatus.OPEN
                    : RoundStatus.SCHEDULED, null, null, null);
            roundIds.put(n, EntityMapper.id(rounds.save(EntityMapper.copy(round, new RoundEntity()))));
        }
        rounds.flush();
        List<MatchEntity> entities = new ArrayList<>();
        for (Fixture f : fixtures) {
            Match match = new Match(null, roundIds.get(f.round()), f.homeClubId(), f.awayClubId(), 0, 0,
                    MatchStatus.SCHEDULED, 0, null);
            entities.add(EntityMapper.copy(match, new MatchEntity()));
        }
        matches.saveAllAndFlush(entities);
        return saved;
    }

    @Override
    public List<Round> findRounds(Long championshipId) {
        return rounds.findByChampionshipIdOrderByNumber(championshipId).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public Optional<Round> findRound(Long championshipId, int number) {
        return rounds.findByChampionshipIdAndNumber(championshipId, number).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<Round> findRoundById(Long roundId) {
        return rounds.findById(roundId).map(EntityMapper::toDomain);
    }

    @Override
    public Round saveRound(Round round) {
        RoundEntity entity = round.getId() == null ? new RoundEntity() : rounds.findById(round.getId()).orElseThrow();
        return EntityMapper.toDomain(rounds.saveAndFlush(EntityMapper.copy(round, entity)));
    }
}
