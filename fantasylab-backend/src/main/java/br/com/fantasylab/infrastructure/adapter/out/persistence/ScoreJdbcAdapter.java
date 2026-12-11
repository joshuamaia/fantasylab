package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Round scores, written with PostgreSQL upserts so that re-processing never duplicates rows. */
@Component
public class ScoreJdbcAdapter implements ScoreRepositoryPort {

    private static final RowMapper<PlayerScore> PLAYER = (rs, i) -> new PlayerScore(rs.getLong("round_id"),
            rs.getLong("player_id"), rs.getLong("match_id"), rs.getLong("club_id"), rs.getBigDecimal("points"),
            rs.getInt("minutes_played"), rs.getInt("goals"), rs.getInt("assists"), rs.getInt("saves"),
            rs.getInt("yellow_cards"), rs.getInt("red_cards"));
    private static final RowMapper<TeamScore> TEAM = (rs, i) -> new TeamScore(rs.getLong("round_id"),
            rs.getLong("fantasy_team_id"), rs.getBigDecimal("points"), rs.getBoolean("final"));

    private final NamedParameterJdbcTemplate jdbc;

    public ScoreJdbcAdapter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void upsertPlayerScores(Long roundId, Collection<PlayerScore> scores) {
        if (scores.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = scores.stream().map(s -> new MapSqlParameterSource()
                .addValue("roundId", roundId).addValue("playerId", s.playerId()).addValue("matchId", s.matchId())
                .addValue("clubId", s.clubId()).addValue("points", s.points()).addValue("minutes", s.minutesPlayed())
                .addValue("goals", s.goals()).addValue("assists", s.assists()).addValue("saves", s.saves())
                .addValue("yellow", s.yellowCards()).addValue("red", s.redCards()))
                .toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate("""
                INSERT INTO player_scores (round_id, player_id, match_id, club_id, points, minutes_played, goals,
                                           assists, saves, yellow_cards, red_cards, updated_at)
                VALUES (:roundId, :playerId, :matchId, :clubId, :points, :minutes, :goals, :assists, :saves,
                        :yellow, :red, now())
                ON CONFLICT (round_id, player_id) DO UPDATE SET
                    points = EXCLUDED.points, minutes_played = EXCLUDED.minutes_played, goals = EXCLUDED.goals,
                    assists = EXCLUDED.assists, saves = EXCLUDED.saves, yellow_cards = EXCLUDED.yellow_cards,
                    red_cards = EXCLUDED.red_cards, updated_at = now()
                """, batch);
    }

    @Override
    public List<PlayerScore> findPlayerScoresByRound(Long roundId) {
        return jdbc.query("SELECT * FROM player_scores WHERE round_id = :id ORDER BY player_id",
                Map.of("id", roundId), PLAYER);
    }

    @Override
    public List<PlayerScore> findPlayerScoresByPlayer(Long playerId) {
        return jdbc.query("SELECT * FROM player_scores WHERE player_id = :id ORDER BY round_id",
                Map.of("id", playerId), PLAYER);
    }

    @Override
    public void upsertTeamScores(Long roundId, Collection<TeamScore> scores) {
        if (scores.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = scores.stream().map(s -> new MapSqlParameterSource()
                .addValue("roundId", roundId).addValue("teamId", s.teamId()).addValue("points", s.points())
                .addValue("final", s.finalScore())).toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate("""
                INSERT INTO fantasy_team_scores (round_id, fantasy_team_id, points, final, updated_at)
                VALUES (:roundId, :teamId, :points, :final, now())
                ON CONFLICT (round_id, fantasy_team_id) DO UPDATE SET
                    points = EXCLUDED.points, final = EXCLUDED.final, updated_at = now()
                """, batch);
    }

    @Override
    public List<TeamScore> findTeamScoresByRound(Long roundId) {
        return jdbc.query("SELECT * FROM fantasy_team_scores WHERE round_id = :id ORDER BY fantasy_team_id",
                Map.of("id", roundId), TEAM);
    }

    @Override
    public List<TeamScore> findTeamScoresByTeam(Long teamId) {
        return jdbc.query("SELECT * FROM fantasy_team_scores WHERE fantasy_team_id = :id ORDER BY round_id",
                Map.of("id", teamId), TEAM);
    }
}
