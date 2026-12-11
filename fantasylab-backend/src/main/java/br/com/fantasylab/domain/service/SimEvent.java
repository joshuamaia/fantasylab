package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.EventType;

/** Event produced by the match engine before being persisted. */
public record SimEvent(int sequence, int minute, EventType type, Long playerId, Long clubId, Long relatedPlayerId) {
}
