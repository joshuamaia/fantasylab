package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.MarketTransaction;
import br.com.fantasylab.domain.model.RankingSnapshot;
import br.com.fantasylab.domain.port.out.MarketTransactionRepositoryPort;
import br.com.fantasylab.domain.port.out.RankingHistoryRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.RankingHistoryEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.MarketTransactionJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.RankingHistoryJpaRepository;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.RoundJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RankingAndMarketPersistenceAdapter implements RankingHistoryRepositoryPort,
        MarketTransactionRepositoryPort {

    private final RankingHistoryJpaRepository rankings;
    private final MarketTransactionJpaRepository transactions;
    private final RoundJpaRepository rounds;

    public RankingAndMarketPersistenceAdapter(RankingHistoryJpaRepository rankings,
                                              MarketTransactionJpaRepository transactions, RoundJpaRepository rounds) {
        this.rankings = rankings;
        this.transactions = transactions;
        this.rounds = rounds;
    }

    @Override
    public void saveAll(List<RankingSnapshot> entries) {
        Set<String> existing = new HashSet<>();
        entries.stream().map(RankingSnapshot::roundId).distinct()
                .forEach(roundId -> rankings.findByRoundIdOrderByPosition(roundId)
                        .forEach(e -> existing.add(EntityMapper.toDomain(e, Map.of()).teamId() + ":" + roundId)));
        rankings.saveAllAndFlush(entries.stream()
                .filter(e -> !existing.contains(e.teamId() + ":" + e.roundId()))
                .map(EntityMapper::newEntity).toList());
    }

    @Override
    public List<RankingSnapshot> findByRound(Long roundId) {
        return map(rankings.findByRoundIdOrderByPosition(roundId));
    }

    @Override
    public List<RankingSnapshot> findByTeam(Long teamId) {
        return map(rankings.findByTeamIdOrderByRoundId(teamId));
    }

    @Override
    public List<RankingSnapshot> findLatest() {
        return map(rankings.findLatest());
    }

    private List<RankingSnapshot> map(List<RankingHistoryEntity> entities) {
        Map<Long, Integer> numbers = rounds.findAllById(entities.stream().map(EntityMapper::roundId).distinct().toList())
                .stream().collect(Collectors.toMap(EntityMapper::id, r -> EntityMapper.toDomain(r).getNumber()));
        return entities.stream().map(e -> EntityMapper.toDomain(e, numbers)).toList();
    }

    @Override
    public MarketTransaction save(MarketTransaction transaction) {
        return EntityMapper.toDomain(transactions.save(EntityMapper.newEntity(transaction)));
    }

    @Override
    public List<MarketTransaction> findByTeam(Long teamId, int limit) {
        return transactions.findByTeamIdOrderByIdDesc(teamId, PageRequest.of(0, limit)).stream()
                .map(EntityMapper::toDomain).toList();
    }
}
