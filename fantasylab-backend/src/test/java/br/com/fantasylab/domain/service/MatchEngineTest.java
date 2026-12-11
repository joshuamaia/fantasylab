package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.TestData;
import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MatchEngineTest {

    private final MatchEngine engine = new MatchEngine();
    private final SquadSelector selector = new SquadSelector();
    private final List<Player> home = TestData.squad(1L, 100);
    private final List<Player> away = TestData.squad(2L, 200);

    private MatchState newState(long seed) {
        return new MatchState(1L, selector.select(1L, home, SeededRandom.of(seed, 1)),
                selector.select(2L, away, SeededRandom.of(seed, 2)));
    }

    private List<SimEvent> play(long seed) {
        MatchState state = newState(seed);
        List<SimEvent> events = new ArrayList<>();
        for (int minute = 1; minute <= 90; minute++) {
            events.addAll(engine.simulateMinute(state, minute, SeededRandom.of(seed, 1, minute)));
        }
        events.addAll(engine.finish(state));
        return events;
    }

    @ParameterizedTest(name = "seed {0}")
    @ValueSource(longs = {1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 377, 610, 987})
    @DisplayName("generated events are consistent")
    void consistency(long seed) {
        MatchState state = newState(seed);
        List<SimEvent> events = new ArrayList<>();
        Set<Long> leftPitch = new HashSet<>();
        Map<Long, Long> clubOf = new HashMap<>();
        home.forEach(p -> clubOf.put(p.getId(), 1L));
        away.forEach(p -> clubOf.put(p.getId(), 2L));
        for (int minute = 1; minute <= 90; minute++) {
            List<SimEvent> generated = engine.simulateMinute(state, minute, SeededRandom.of(seed, 1, minute));
            for (int i = 0; i < generated.size(); i++) {
                SimEvent e = generated.get(i);
                assertThat(e.minute()).isEqualTo(minute);
                // a player never acts for another club
                assertThat(clubOf.get(e.playerId())).isEqualTo(e.clubId());
                // sent-off or substituted players produce no further events
                if (e.type() != EventType.SUBSTITUTION) {
                    assertThat(leftPitch).doesNotContain(e.playerId());
                }
                if (e.type() == EventType.ASSIST) {
                    SimEvent previous = generated.get(i - 1);
                    assertThat(previous.type()).isEqualTo(EventType.GOAL);
                    assertThat(previous.playerId()).isEqualTo(e.relatedPlayerId());
                    assertThat(previous.clubId()).isEqualTo(e.clubId());
                    assertThat(e.playerId()).isNotEqualTo(previous.playerId());
                }
                if (e.type() == EventType.GOALKEEPER_SAVE || e.type() == EventType.PENALTY_SAVE
                        || e.type() == EventType.GOAL_CONCEDED) {
                    assertThat(state.participation(e.playerId()).player().getPosition())
                            .isEqualTo(Position.GOALKEEPER);
                }
                if (e.type() == EventType.RED_CARD) {
                    leftPitch.add(e.playerId());
                }
                if (e.type() == EventType.SUBSTITUTION) {
                    leftPitch.add(e.relatedPlayerId());
                }
            }
            events.addAll(generated);
        }
        events.addAll(engine.finish(state));

        long homeGoals = count(events, EventType.GOAL, 1L) + count(events, EventType.OWN_GOAL, 2L);
        long awayGoals = count(events, EventType.GOAL, 2L) + count(events, EventType.OWN_GOAL, 1L);
        assertThat(state.homeGoals()).isEqualTo(homeGoals);
        assertThat(state.awayGoals()).isEqualTo(awayGoals);

        // clean sheets only at the end, only for defensive players with 60+ minutes and no goal conceded
        events.stream().filter(e -> e.type() == EventType.CLEAN_SHEET).forEach(e -> {
            assertThat(e.minute()).isEqualTo(90);
            MatchState.Participation p = state.participation(e.playerId());
            assertThat(p.player().getPosition().isDefensive()).isTrue();
            assertThat(p.minutesPlayed(90)).isGreaterThanOrEqualTo(60);
            assertThat(state.goals(state.opponentOf(e.clubId()))).isZero();
        });

        assertThat(events).extracting(SimEvent::sequence).doesNotHaveDuplicates().isSorted();
    }

    private long count(List<SimEvent> events, EventType type, long clubId) {
        return events.stream().filter(e -> e.type() == type && e.clubId() == clubId).count();
    }

    @Test
    @DisplayName("same seed produces exactly the same match")
    void deterministic() {
        assertThat(play(99L)).isEqualTo(play(99L));
        assertThat(play(99L)).isNotEqualTo(play(100L));
    }

    @Test
    @DisplayName("rebuilding the state from persisted events continues the match identically (resume)")
    void resumeFromPersistedEvents() {
        long seed = 1234L;
        List<SimEvent> full = play(seed);

        MatchState first = newState(seed);
        List<SimEvent> persisted = new ArrayList<>();
        for (int minute = 1; minute <= 45; minute++) {
            persisted.addAll(engine.simulateMinute(first, minute, SeededRandom.of(seed, 1, minute)));
        }
        // "crash": a fresh state is rebuilt only from what was persisted
        MatchState rebuilt = newState(seed);
        persisted.forEach(rebuilt::apply);
        List<SimEvent> resumed = new ArrayList<>(persisted);
        for (int minute = 46; minute <= 90; minute++) {
            resumed.addAll(engine.simulateMinute(rebuilt, minute, SeededRandom.of(seed, 1, minute)));
        }
        resumed.addAll(engine.finish(rebuilt));
        assertThat(resumed).isEqualTo(full);
    }

    @Test
    @DisplayName("positions drive the probabilities of goals, assists, tackles and saves")
    void positionWeights() {
        Map<Long, Player> byId = new HashMap<>();
        home.forEach(p -> byId.put(p.getId(), p));
        away.forEach(p -> byId.put(p.getId(), p));
        Map<EventType, Map<Position, Long>> counts = new EnumMap<>(EventType.class);
        int matches = 200;
        for (long seed = 1; seed <= matches; seed++) {
            for (SimEvent e : play(seed)) {
                counts.computeIfAbsent(e.type(), k -> new EnumMap<>(Position.class))
                        .merge(byId.get(e.playerId()).getPosition(), 1L, Long::sum);
            }
        }
        Map<Position, Long> goals = counts.get(EventType.GOAL);
        Map<Position, Long> assists = counts.get(EventType.ASSIST);
        Map<Position, Long> tackles = counts.get(EventType.TACKLE);
        assertThat(goals.getOrDefault(Position.FORWARD, 0L))
                .isGreaterThan(goals.getOrDefault(Position.MIDFIELDER, 0L));
        assertThat(goals.getOrDefault(Position.MIDFIELDER, 0L))
                .isGreaterThan(goals.getOrDefault(Position.DEFENDER, 0L));
        assertThat(assists.getOrDefault(Position.MIDFIELDER, 0L))
                .isGreaterThan(assists.getOrDefault(Position.DEFENDER, 0L))
                .isGreaterThan(assists.getOrDefault(Position.GOALKEEPER, 0L));
        long defensive = tackles.getOrDefault(Position.DEFENDER, 0L) + tackles.getOrDefault(Position.FULLBACK, 0L);
        assertThat(defensive).isGreaterThan(tackles.getOrDefault(Position.FORWARD, 0L) * 4);
        assertThat(counts.get(EventType.GOALKEEPER_SAVE).keySet()).containsOnly(Position.GOALKEEPER);

        double goalsPerMatch = goals.values().stream().mapToLong(Long::longValue).sum() / (double) matches;
        assertThat(goalsPerMatch).isBetween(1.5, 4.5);
    }

    @Test
    @DisplayName("injured and suspended players are never selected")
    void squadSelection() {
        List<Player> squad = TestData.squad(3L, 300).stream().map(p -> p.getId() == 300 || p.getId() == 315
                ? TestData.player(p.getId(), 3L, p.getPosition(), "5", PlayerStatus.INJURED)
                : p).toList();
        Squad selected = selector.select(3L, squad, SeededRandom.of(1L));
        assertThat(selected.starters()).hasSize(11);
        assertThat(selected.starters()).extracting(Player::getId).doesNotContain(300L, 315L).doesNotHaveDuplicates();
        assertThat(selected.bench()).extracting(Player::getId).doesNotContain(300L, 315L);
        assertThat(selected.starters().stream().filter(p -> p.getPosition() == Position.GOALKEEPER)).hasSize(1);
    }
}
