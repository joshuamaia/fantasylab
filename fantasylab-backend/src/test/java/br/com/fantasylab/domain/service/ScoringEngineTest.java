package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.model.ScoringRule;
import br.com.fantasylab.domain.model.ScoringRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ScoringEngineTest {

    private final ScoringEngine engine = new ScoringEngine();
    private final ScoringRules rules = ScoringRules.defaults();

    @Test
    @DisplayName("sums the default points of each event")
    void sumsEvents() {
        BigDecimal points = engine.playerPoints(List.of(EventType.GOAL, EventType.ASSIST, EventType.TACKLE,
                EventType.FOUL, EventType.YELLOW_CARD), rules);
        // 8.0 + 5.0 + 1.2 - 0.3 - 1.0
        assertThat(points).isEqualByComparingTo("12.90");
    }

    @Test
    @DisplayName("applies every rule of the specification table")
    void defaultTable() {
        Map<EventType, String> expected = Map.ofEntries(
                Map.entry(EventType.GOAL, "8.0"), Map.entry(EventType.ASSIST, "5.0"),
                Map.entry(EventType.TACKLE, "1.2"), Map.entry(EventType.SHOT_SAVED, "1.0"),
                Map.entry(EventType.SHOT_POST, "3.0"), Map.entry(EventType.GOALKEEPER_SAVE, "1.5"),
                Map.entry(EventType.PENALTY_SAVE, "7.0"), Map.entry(EventType.CLEAN_SHEET, "5.0"),
                Map.entry(EventType.FOUL, "-0.3"), Map.entry(EventType.YELLOW_CARD, "-1.0"),
                Map.entry(EventType.RED_CARD, "-3.0"), Map.entry(EventType.OWN_GOAL, "-5.0"),
                Map.entry(EventType.PENALTY_MISSED, "-4.0"), Map.entry(EventType.GOAL_CONCEDED, "-1.0"));
        expected.forEach((type, value) ->
                assertThat(engine.playerPoints(List.of(type), rules)).as(type.name()).isEqualByComparingTo(value));
    }

    @Test
    @DisplayName("a player can have a negative score")
    void negativeScore() {
        BigDecimal points = engine.playerPoints(List.of(EventType.OWN_GOAL, EventType.RED_CARD, EventType.FOUL), rules);
        assertThat(points).isEqualByComparingTo("-8.30");
    }

    @Test
    @DisplayName("substitutions are not scoring events")
    void nonScoringEvent() {
        assertThat(engine.playerPoints(List.of(EventType.SUBSTITUTION), rules)).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("custom rules replace the defaults")
    void customRules() {
        ScoringRules custom = ScoringRules.of(List.of(new ScoringRule(EventType.GOAL, new BigDecimal("10"))));
        assertThat(engine.playerPoints(List.of(EventType.GOAL, EventType.GOAL), custom)).isEqualByComparingTo("20");
        assertThat(engine.playerPoints(List.of(EventType.ASSIST), custom)).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("captain receives a 1.5 multiplier")
    void captainMultiplier() {
        Map<Long, BigDecimal> points = Map.of(1L, new BigDecimal("10.00"), 2L, new BigDecimal("4.00"));
        assertThat(engine.teamPoints(List.of(1L, 2L), 1L, points)).isEqualByComparingTo("19.00");
    }

    @Test
    @DisplayName("captain multiplier also applies to negative scores")
    void captainNegative() {
        Map<Long, BigDecimal> points = Map.of(1L, new BigDecimal("-4.00"), 2L, new BigDecimal("3.00"));
        // -4 x 1.5 + 3 = -3
        assertThat(engine.teamPoints(List.of(1L, 2L), 1L, points)).isEqualByComparingTo("-3.00");
    }

    @Test
    @DisplayName("players without events count as zero")
    void missingPlayers() {
        assertThat(engine.teamPoints(List.of(1L, 2L, 3L), 3L, Map.of(1L, new BigDecimal("2.5"))))
                .isEqualByComparingTo("2.50");
    }
}
