package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Position;

import java.math.BigDecimal;

public record SnapshotPlayer(Long playerId, String playerName, Long clubId, Position position, BigDecimal price) {
}
