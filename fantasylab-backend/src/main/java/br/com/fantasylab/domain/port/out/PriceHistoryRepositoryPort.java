package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.PriceChange;

import java.util.List;

public interface PriceHistoryRepositoryPort {
    boolean existsForRound(Long roundId);
    void saveAll(List<PriceChange> changes);
    List<PriceChange> findByPlayer(Long playerId);
    List<PriceChange> findByRound(Long roundId);
}
