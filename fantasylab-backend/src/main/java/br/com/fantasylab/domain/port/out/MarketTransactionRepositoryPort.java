package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.MarketTransaction;

import java.util.List;

public interface MarketTransactionRepositoryPort {
    MarketTransaction save(MarketTransaction transaction);
    List<MarketTransaction> findByTeam(Long teamId, int limit);
}
