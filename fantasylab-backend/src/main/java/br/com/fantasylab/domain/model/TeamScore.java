package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

public record TeamScore(Long roundId, Long teamId, BigDecimal points, boolean finalScore) {
}
