package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

/** Input for ranking calculation. */
public record RankingCandidate(Long teamId, BigDecimal totalPoints, BigDecimal lastRoundPoints, BigDecimal patrimony) {
}
