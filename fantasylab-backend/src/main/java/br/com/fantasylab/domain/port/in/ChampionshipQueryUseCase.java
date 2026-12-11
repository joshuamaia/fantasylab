package br.com.fantasylab.domain.port.in;

import java.util.List;

public interface ChampionshipQueryUseCase {
    Views.ChampionshipView current();
    List<Views.StandingView> standings();
    List<Views.RoundView> rounds();
    Views.RoundView round(int number);
    Views.MatchDetailView match(Long matchId);
    List<Views.MatchView> matches(Integer roundNumber, Long clubId);
    List<Views.ClubView> clubs();
    List<Views.PlayerView> clubPlayers(Long clubId, Long userId);
    Views.ClubView club(Long clubId);
    Views.PlayerDetailView player(Long playerId, Long userId);
}
