package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.port.out.DemoDataPort;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoDataJdbcAdapter implements DemoDataPort {

    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;

    public DemoDataJdbcAdapter(JdbcTemplate jdbc, EntityManager entityManager) {
        this.jdbc = jdbc;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void wipeAll() {
        entityManager.clear();
        jdbc.execute("""
                TRUNCATE TABLE simulation_errors, simulation_executions, market_transactions, ranking_history,
                    player_price_history, scoring_rule_snapshots, scoring_rules, fantasy_team_scores, player_scores,
                    lineup_snapshot_players, lineup_snapshots, lineup_players, lineups, fantasy_teams, match_events,
                    matches, rounds, championships, player_attributes, players, clubs, users
                RESTART IDENTITY CASCADE
                """);
    }
}
