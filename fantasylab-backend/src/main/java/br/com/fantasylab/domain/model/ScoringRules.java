package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.EventType;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Immutable set of scoring rules (points per event type). */
public final class ScoringRules {

    private final Map<EventType, BigDecimal> points;

    private ScoringRules(Map<EventType, BigDecimal> points) {
        this.points = points;
    }

    public static ScoringRules of(Collection<ScoringRule> rules) {
        Map<EventType, BigDecimal> map = new EnumMap<>(EventType.class);
        rules.forEach(r -> map.put(r.eventType(), Money.scale(r.points())));
        return new ScoringRules(map);
    }

    /** Default rules defined by the FantasyLab specification. */
    public static ScoringRules defaults() {
        return of(List.of(
                new ScoringRule(EventType.GOAL, Money.of("8.0")),
                new ScoringRule(EventType.ASSIST, Money.of("5.0")),
                new ScoringRule(EventType.TACKLE, Money.of("1.2")),
                new ScoringRule(EventType.SHOT_SAVED, Money.of("1.0")),
                new ScoringRule(EventType.SHOT_POST, Money.of("3.0")),
                new ScoringRule(EventType.GOALKEEPER_SAVE, Money.of("1.5")),
                new ScoringRule(EventType.PENALTY_SAVE, Money.of("7.0")),
                new ScoringRule(EventType.CLEAN_SHEET, Money.of("5.0")),
                new ScoringRule(EventType.FOUL, Money.of("-0.3")),
                new ScoringRule(EventType.YELLOW_CARD, Money.of("-1.0")),
                new ScoringRule(EventType.RED_CARD, Money.of("-3.0")),
                new ScoringRule(EventType.OWN_GOAL, Money.of("-5.0")),
                new ScoringRule(EventType.PENALTY_MISSED, Money.of("-4.0")),
                new ScoringRule(EventType.GOAL_CONCEDED, Money.of("-1.0"))));
    }

    public BigDecimal pointsFor(EventType type) {
        if (!type.isScoring()) {
            return Money.ZERO;
        }
        return points.getOrDefault(type, Money.ZERO);
    }

    public List<ScoringRule> asList() {
        return points.entrySet().stream().map(e -> new ScoringRule(e.getKey(), e.getValue())).toList();
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }
}
