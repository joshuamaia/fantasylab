package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

/** Persisted ranking position of a team after a round. */
public record RankingSnapshot(Long roundId, int roundNumber, Long teamId, int position, BigDecimal roundPoints,
                              BigDecimal totalPoints, BigDecimal patrimony) {
}
