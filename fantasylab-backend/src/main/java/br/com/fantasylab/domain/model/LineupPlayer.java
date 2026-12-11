package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Position;

import java.math.BigDecimal;

public record LineupPlayer(Long playerId, Position position, BigDecimal purchasePrice) {
}
