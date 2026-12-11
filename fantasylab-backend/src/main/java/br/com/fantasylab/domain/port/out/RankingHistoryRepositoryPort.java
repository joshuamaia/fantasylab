package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.RankingSnapshot;

import java.util.List;

public interface RankingHistoryRepositoryPort {
    void saveAll(List<RankingSnapshot> entries);
    List<RankingSnapshot> findByRound(Long roundId);
    List<RankingSnapshot> findByTeam(Long teamId);
    List<RankingSnapshot> findLatest();
}
