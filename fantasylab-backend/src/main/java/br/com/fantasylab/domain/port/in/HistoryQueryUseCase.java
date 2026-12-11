package br.com.fantasylab.domain.port.in;

import java.util.List;

public interface HistoryQueryUseCase {
    List<Views.LineupHistoryView> lineups(Long userId);
    List<Views.TeamRoundHistoryView> teamRounds(Long userId);
    List<Views.PlayerRoundScoreLine> playerScores(int roundNumber);
    Views.PageView<Views.EventView> events(Integer roundNumber, Long matchId, int page, int size);
    List<Views.PricePointView> prices(Long playerId);
    List<Views.MatchView> results();
}
