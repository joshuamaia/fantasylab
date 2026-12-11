package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.PriceChange;
import br.com.fantasylab.domain.port.out.PriceHistoryRepositoryPort;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class PriceHistoryJdbcAdapter implements PriceHistoryRepositoryPort {

    private static final RowMapper<PriceChange> MAPPER = (rs, i) -> new PriceChange(rs.getLong("player_id"),
            rs.getLong("round_id"), rs.getBigDecimal("old_price"), rs.getBigDecimal("new_price"),
            rs.getBigDecimal("variation"), rs.getBigDecimal("round_points"));

    private final NamedParameterJdbcTemplate jdbc;

    public PriceHistoryJdbcAdapter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existsForRound(Long roundId) {
        Boolean exists = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM player_price_history WHERE round_id = :id)",
                Map.of("id", roundId), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void saveAll(List<PriceChange> changes) {
        if (changes.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = changes.stream().map(c -> new MapSqlParameterSource()
                .addValue("playerId", c.playerId()).addValue("roundId", c.roundId()).addValue("old", c.oldPrice())
                .addValue("new", c.newPrice()).addValue("variation", c.variation()).addValue("points", c.roundPoints()))
                .toArray(SqlParameterSource[]::new);
        // ON CONFLICT DO NOTHING: a round is never valued twice for the same player.
        jdbc.batchUpdate("""
                INSERT INTO player_price_history (player_id, round_id, old_price, new_price, variation, round_points)
                VALUES (:playerId, :roundId, :old, :new, :variation, :points)
                ON CONFLICT (player_id, round_id) DO NOTHING
                """, batch);
    }

    @Override
    public List<PriceChange> findByPlayer(Long playerId) {
        return jdbc.query("SELECT * FROM player_price_history WHERE player_id = :id ORDER BY round_id",
                Map.of("id", playerId), MAPPER);
    }

    @Override
    public List<PriceChange> findByRound(Long roundId) {
        return jdbc.query("SELECT * FROM player_price_history WHERE round_id = :id ORDER BY variation DESC",
                Map.of("id", roundId), MAPPER);
    }
}
