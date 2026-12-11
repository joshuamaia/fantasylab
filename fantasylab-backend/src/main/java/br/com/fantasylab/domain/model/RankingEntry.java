package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

public record RankingEntry(int position, Long teamId, BigDecimal totalPoints, BigDecimal lastRoundPoints,
                           BigDecimal patrimony) {
}
