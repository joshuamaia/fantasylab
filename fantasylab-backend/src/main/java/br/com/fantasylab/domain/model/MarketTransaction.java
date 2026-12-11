package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketTransaction(Long id, Long teamId, Long playerId, Integer roundNumber, TransactionType type,
                                BigDecimal price, BigDecimal balanceAfter, Instant createdAt) {
}
