package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.PageResult;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.MatchEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.MatchJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Matches through JPA; match events through batched JDBC (high volume, append-only). */
@Component
public class MatchPersistenceAdapter implements MatchRepositoryPort {

    private static final String EVENT_COLUMNS =
            "id, match_id, round_id, sequence, minute, type, player_id, club_id, related_player_id";
    private static final RowMapper<MatchEvent> EVENT_MAPPER = (rs, i) -> new MatchEvent(rs.getLong("id"),
            rs.getLong("match_id"), rs.getLong("round_id"), rs.getInt("sequence"), rs.getInt("minute"),
            EventType.valueOf(rs.getString("type")), rs.getLong("player_id"), rs.getLong("club_id"),
            rs.getObject("related_player_id", Long.class));

    private final MatchJpaRepository repository;
    private final NamedParameterJdbcTemplate jdbc;

    public MatchPersistenceAdapter(MatchJpaRepository repository, NamedParameterJdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override
    public List<Match> findByRound(Long roundId) {
        return repository.findByRoundIdOrderById(roundId).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public java.util.Optional<Match> findById(Long id) {
        return repository.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public List<Match> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public void saveAll(List<Match> matches) {
        Map<Long, MatchEntity> existing = repository.findAllById(matches.stream().map(Match::getId).toList())
                .stream().collect(Collectors.toMap(EntityMapper::id, Function.identity()));
        repository.saveAllAndFlush(matches.stream().map(m -> EntityMapper.copy(m,
                m.getId() == null ? new MatchEntity() : existing.get(m.getId()))).toList());
    }

    @Override
    public List<MatchEvent> findEventsByMatch(Long matchId) {
        return jdbc.query("SELECT " + EVENT_COLUMNS + " FROM match_events WHERE match_id = :id ORDER BY sequence",
                Map.of("id", matchId), EVENT_MAPPER);
    }

    @Override
    public List<MatchEvent> findEventsByRound(Long roundId) {
        return jdbc.query("SELECT " + EVENT_COLUMNS + " FROM match_events WHERE round_id = :id ORDER BY match_id, sequence",
                Map.of("id", roundId), EVENT_MAPPER);
    }

    @Override
    public List<MatchEvent> findRecentEventsByRound(Long roundId, Collection<EventType> types, int limit) {
        return jdbc.query("SELECT " + EVENT_COLUMNS + " FROM match_events WHERE round_id = :id AND type IN (:types)"
                        + " ORDER BY minute DESC, id DESC LIMIT :limit",
                new MapSqlParameterSource("id", roundId).addValue("types", names(types)).addValue("limit", limit),
                EVENT_MAPPER);
    }

    @Override
    public PageResult<MatchEvent> findEvents(Long roundId, Long matchId, Collection<EventType> types, int page,
                                             int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (roundId != null) {
            where.append(" AND round_id = :roundId");
            params.addValue("roundId", roundId);
        }
        if (matchId != null) {
            where.append(" AND match_id = :matchId");
            params.addValue("matchId", matchId);
        }
        if (types != null && !types.isEmpty()) {
            where.append(" AND type IN (:types)");
            params.addValue("types", names(types));
        }
        int safeSize = Math.clamp(size, 1, 200);
        int safePage = Math.max(0, page);
        Long total = jdbc.queryForObject("SELECT count(*) FROM match_events" + where, params, Long.class);
        params.addValue("limit", safeSize).addValue("offset", (long) safePage * safeSize);
        List<MatchEvent> content = jdbc.query("SELECT " + EVENT_COLUMNS + " FROM match_events" + where
                + " ORDER BY round_id DESC, match_id, sequence LIMIT :limit OFFSET :offset", params, EVENT_MAPPER);
        return new PageResult<>(content, safePage, safeSize, total == null ? 0 : total);
    }

    @Override
    public void saveEvents(List<MatchEvent> events) {
        if (events.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = events.stream().map(e -> new MapSqlParameterSource()
                .addValue("matchId", e.matchId()).addValue("roundId", e.roundId()).addValue("sequence", e.sequence())
                .addValue("minute", e.minute()).addValue("type", e.type().name()).addValue("playerId", e.playerId())
                .addValue("clubId", e.clubId()).addValue("related", e.relatedPlayerId()))
                .toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate("INSERT INTO match_events (match_id, round_id, sequence, minute, type, player_id, club_id,"
                + " related_player_id) VALUES (:matchId, :roundId, :sequence, :minute, :type, :playerId, :clubId,"
                + " :related)", batch);
    }

    @Override
    public long countEvents() {
        Long count = jdbc.queryForObject("SELECT count(*) FROM match_events", Map.of(), Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countEventsByRound(Long roundId) {
        Long count = jdbc.queryForObject("SELECT count(*) FROM match_events WHERE round_id = :id",
                Map.of("id", roundId), Long.class);
        return count == null ? 0 : count;
    }

    private List<String> names(Collection<EventType> types) {
        return types.stream().map(Enum::name).toList();
    }
}
