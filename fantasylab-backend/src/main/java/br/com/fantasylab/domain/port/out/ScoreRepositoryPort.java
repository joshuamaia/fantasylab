package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.TeamScore;

import java.util.Collection;
import java.util.List;

public interface ScoreRepositoryPort {
    /** Inserts or replaces the round score of each player (idempotent). */
    void upsertPlayerScores(Long roundId, Collection<PlayerScore> scores);
    List<PlayerScore> findPlayerScoresByRound(Long roundId);
    List<PlayerScore> findPlayerScoresByPlayer(Long playerId);

    /** Inserts or replaces the round score of each fantasy team (idempotent). */
    void upsertTeamScores(Long roundId, Collection<TeamScore> scores);
    List<TeamScore> findTeamScoresByRound(Long roundId);
    List<TeamScore> findTeamScoresByTeam(Long teamId);
}
