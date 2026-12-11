package br.com.fantasylab.integration;

import br.com.fantasylab.application.usecase.HistoryService;
import br.com.fantasylab.application.usecase.LineupService;
import br.com.fantasylab.application.usecase.MarketService;
import br.com.fantasylab.application.usecase.ScoringRuleService;
import br.com.fantasylab.application.usecase.seed.DemoDataService;
import br.com.fantasylab.application.usecase.simulation.SimulationService;
import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.ScoringRule;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.SimulationTickUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration with a real PostgreSQL (Testcontainers): migrations, deterministic seed,
 * security, market rules, simulation idempotency, interrupted-simulation recovery and history.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FantasyLabIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DemoDataService demoData;
    @Autowired SimulationService simulations;
    @Autowired SimulationTickUseCase ticks;
    @Autowired MarketService market;
    @Autowired LineupService lineups;
    @Autowired HistoryService history;
    @Autowired ScoringRuleService scoringRules;
    @Autowired ChampionshipRepositoryPort championships;
    @Autowired MatchRepositoryPort matches;
    @Autowired SimulationExecutionRepositoryPort executions;
    @Autowired ClubRepositoryPort clubs;
    @Autowired PlayerRepositoryPort players;
    @Autowired UserRepositoryPort users;

    private Long userId(String username) {
        return users.findByUsername(username).map(User::id).orElseThrow();
    }

    private String token(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    @Test
    @Order(1)
    @DisplayName("seed: 20 clubs, 400 players, 10 participants, 38 rounds, 3 finished and round 4 open")
    void seed() {
        assertThat(clubs.count()).isEqualTo(20);
        assertThat(players.findAll()).hasSize(400);
        assertThat(jdbc.queryForList("SELECT count(*) c FROM players GROUP BY club_id", Long.class))
                .hasSize(20).allMatch(c -> c == 20);
        assertThat(count("fantasy_teams")).isEqualTo(10);
        Championship c = championships.findCurrent().orElseThrow();
        assertThat(championships.findRounds(c.getId())).hasSize(38);
        assertThat(count("matches")).isEqualTo(380);
        assertThat(championships.findRounds(c.getId()).stream()
                .filter(r -> r.getStatus() == RoundStatus.FINISHED)).hasSize(3);
        assertThat(c.getCurrentRound()).isEqualTo(4);
        assertThat(c.isMarketOpen()).isTrue();
        assertThat(count("player_price_history")).isPositive();
        assertThat(count("ranking_history")).isEqualTo(30);
        assertThat(count("lineup_snapshots")).isEqualTo(30);
    }

    @Test
    @Order(2)
    @DisplayName("seed is idempotent: a second run creates nothing")
    void seedIdempotent() {
        long events = count("match_events");
        long playersBefore = count("players");
        assertThat(demoData.seedIfEmpty()).isFalse();
        assertThat(count("match_events")).isEqualTo(events);
        assertThat(count("players")).isEqualTo(playersBefore);
    }

    @Test
    @Order(3)
    @DisplayName("security: login, 401 without token, 403 for players on admin endpoints")
    void security() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());

        String player = token("demo", "demo123");
        String admin = token("admin", "admin123");
        mvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + player))
                .andExpect(status().isOk()).andExpect(jsonPath("$.teamName").value("Demolidores FC"));
        mvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + player))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/simulations").header("Authorization", "Bearer " + player)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speed\":\"FAST\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/scoring-rules").header("Authorization", "Bearer " + player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rules\":[{\"eventType\":\"GOAL\",\"points\":9}]}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.clubs").value(20));
    }

    @Test
    @Order(4)
    @DisplayName("market: insufficient balance and duplicated player are rejected")
    void marketRules() {
        Long demo = userId("demo");
        Views.LineupView lineup = lineups.current(demo);
        Views.LineupPlayerView sold = lineup.players().getFirst();
        Views.LineupView afterSell = market.sell(demo, sold.player().id());
        assertThat(afterSell.balance()).isEqualByComparingTo(lineup.balance().add(sold.player().price()));

        BigDecimal balance = afterSell.balance();
        var tooExpensive = players.findAll().stream()
                .filter(p -> p.getPosition() == sold.player().position() && p.getStatus().canBeHired())
                .filter(p -> p.getPrice().compareTo(balance) > 0).findFirst().orElseThrow();
        assertThatThrownBy(() -> market.buy(demo, tooExpensive.getId()))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE));

        market.buy(demo, sold.player().id());
        assertThatThrownBy(() -> market.buy(demo, sold.player().id()))
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.PLAYER_ALREADY_IN_LINEUP));
        lineups.chooseCaptain(demo, sold.player().id());
        assertThat(lineups.confirm(demo).complete()).isTrue();
    }

    @Test
    @Order(5)
    @DisplayName("simulation: interrupted round resumes without duplicates and is processed only once")
    void simulationResumeAndIdempotency() throws Exception {
        Views.LineupHistoryView before = history.lineups(userId("demo")).getFirst();

        SimulationExecution execution = simulations.startRound(SimulationSpeed.NORMAL, "test");
        Long roundId = execution.getRoundId();
        // market closed and lineups frozen
        assertThat(championships.findCurrent().orElseThrow().isMarketOpen()).isFalse();
        assertThatThrownBy(() -> market.sell(userId("demo"), lineups.current(userId("demo")).players().getFirst()
                .player().id()))
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(ErrorCode.MARKET_CLOSED));
        assertThatThrownBy(() -> simulations.startRound(SimulationSpeed.FAST, "test"))
                .isInstanceOf(BusinessException.class);

        for (int i = 0; i < 40; i++) {
            ticks.advance(execution.getId());
        }
        // simulated crash
        ticks.registerFailure(execution.getId(), "simulated failure", true);
        SimulationExecution interrupted = executions.findById(execution.getId()).orElseThrow();
        assertThat(interrupted.getStatus()).isEqualTo(SimulationStatus.INTERRUPTED);
        assertThat(interrupted.getCurrentMinute()).isEqualTo(40);
        // an interrupted execution does not advance
        assertThat(ticks.advance(execution.getId())).isEqualTo(SimulationTickUseCase.TickResult.DONE);
        long eventsAtCrash = matches.countEventsByRound(roundId);

        simulations.resume(execution.getId(), SimulationSpeed.FAST);
        long deadline = System.currentTimeMillis() + 60_000;
        while (executions.findById(execution.getId()).orElseThrow().getStatus() != SimulationStatus.COMPLETED
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
        }
        SimulationExecution done = executions.findById(execution.getId()).orElseThrow();
        assertThat(done.getStatus()).isEqualTo(SimulationStatus.COMPLETED);
        assertThat(done.getAttempts()).isEqualTo(2);
        assertThat(matches.countEventsByRound(roundId)).isGreaterThan(eventsAtCrash);

        // every match finished and the score matches the persisted goals
        List<Match> roundMatches = matches.findByRound(roundId);
        assertThat(roundMatches).hasSize(10).allMatch(m -> m.getStatus() == MatchStatus.FINISHED);
        for (Match m : roundMatches) {
            List<MatchEvent> events = matches.findEventsByMatch(m.getId());
            long home = events.stream().filter(e -> (e.type() == EventType.GOAL && e.clubId().equals(m.getHomeClubId()))
                    || (e.type() == EventType.OWN_GOAL && e.clubId().equals(m.getAwayClubId()))).count();
            long away = events.stream().filter(e -> (e.type() == EventType.GOAL && e.clubId().equals(m.getAwayClubId()))
                    || (e.type() == EventType.OWN_GOAL && e.clubId().equals(m.getHomeClubId()))).count();
            assertThat(m.getHomeScore()).isEqualTo(home);
            assertThat(m.getAwayScore()).isEqualTo(away);
            assertThat(events).extracting(MatchEvent::sequence).doesNotHaveDuplicates();
        }

        // processing again changes nothing
        long events = count("match_events");
        long prices = count("player_price_history");
        String totals = jdbc.queryForList("SELECT total_points FROM fantasy_teams ORDER BY id", String.class).toString();
        assertThat(ticks.advance(execution.getId())).isEqualTo(SimulationTickUseCase.TickResult.DONE);
        assertThat(count("match_events")).isEqualTo(events);
        assertThat(count("player_price_history")).isEqualTo(prices);
        assertThat(jdbc.queryForList("SELECT total_points FROM fantasy_teams ORDER BY id", String.class)
                .toString()).isEqualTo(totals);

        // team totals = sum of round scores; ranking history consolidated
        Map<Long, BigDecimal> sums = jdbc.queryForList(
                        "SELECT fantasy_team_id, sum(points) s FROM fantasy_team_scores GROUP BY fantasy_team_id")
                .stream().collect(Collectors.toMap(r -> ((Number) r.get("fantasy_team_id")).longValue(),
                        r -> (BigDecimal) r.get("s")));
        jdbc.queryForList("SELECT id, total_points FROM fantasy_teams").forEach(r -> assertThat(
                (BigDecimal) r.get("total_points")).isEqualByComparingTo(
                sums.getOrDefault(((Number) r.get("id")).longValue(), BigDecimal.ZERO)));
        assertThat(count("ranking_history")).isEqualTo(40);

        // next round open
        Championship c = championships.findCurrent().orElseThrow();
        assertThat(c.getCurrentRound()).isEqualTo(5);
        assertThat(c.isMarketOpen()).isTrue();

        // history is preserved after lineup and rule changes
        lineups.changeFormation(userId("demo"), Formation.F_3_5_2);
        scoringRules.update(List.of(new ScoringRule(EventType.GOAL, new BigDecimal("12.0"))));
        Views.LineupHistoryView round3 = history.lineups(userId("demo")).stream()
                .filter(h -> h.roundNumber() == before.roundNumber()).findFirst().orElseThrow();
        assertThat(round3).isEqualTo(before);
        assertThat(scoringRules.snapshot(4)).filteredOn(r -> r.eventType() == EventType.GOAL)
                .first().satisfies(r -> assertThat(r.points()).isEqualByComparingTo("8.0"));
        assertThat(scoringRules.current()).filteredOn(r -> r.eventType() == EventType.GOAL)
                .first().satisfies(r -> assertThat(r.points()).isEqualByComparingTo("12.0"));
    }
}
