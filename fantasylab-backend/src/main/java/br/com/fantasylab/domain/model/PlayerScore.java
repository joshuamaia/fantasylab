package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

/** Points of a player in a round, recalculated from persisted events. */
public record PlayerScore(Long roundId, Long playerId, Long matchId, Long clubId, BigDecimal points,
                          int minutesPlayed, int goals, int assists, int saves, int yellowCards, int redCards) {

    public boolean played() {
        return minutesPlayed > 0;
    }
}
