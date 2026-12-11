package br.com.fantasylab.domain.model;

import java.math.BigDecimal;

public record PriceChange(Long playerId, Long roundId, BigDecimal oldPrice, BigDecimal newPrice,
                          BigDecimal variation, BigDecimal roundPoints) {
}
