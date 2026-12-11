package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.ScoringRules;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

/** Calculates player and fantasy team points from sporting events. */
public class ScoringEngine {

    public static final BigDecimal CAPTAIN_MULTIPLIER = new BigDecimal("1.5");

    /** Sum of the points of all events of a player. */
    public BigDecimal playerPoints(Collection<EventType> events, ScoringRules rules) {
        BigDecimal total = BigDecimal.ZERO;
        for (EventType type : events) {
            total = total.add(rules.pointsFor(type));
        }
        return Money.scale(total);
    }

    /**
     * Team points: sum of the lineup players' points. The captain's points are multiplied
     * by 1.5, including negative scores.
     */
    public BigDecimal teamPoints(Collection<Long> lineupPlayerIds, Long captainId, Map<Long, BigDecimal> playerPoints) {
        BigDecimal total = BigDecimal.ZERO;
        for (Long playerId : lineupPlayerIds) {
            BigDecimal points = playerPoints.getOrDefault(playerId, BigDecimal.ZERO);
            if (playerId.equals(captainId)) {
                points = points.multiply(CAPTAIN_MULTIPLIER);
            }
            total = total.add(points);
        }
        return Money.scale(total);
    }
}
