package br.com.fantasylab.domain.port.in;

import br.com.fantasylab.domain.model.PlayerFilter;

import java.util.List;

public interface MarketUseCase {
    Views.PageView<Views.PlayerView> search(PlayerFilter filter, Long userId);
    Views.MarketStatusView status();
    Views.LineupView buy(Long userId, Long playerId);
    Views.LineupView sell(Long userId, Long playerId);
    List<Views.TransactionView> transactions(Long userId);
}
