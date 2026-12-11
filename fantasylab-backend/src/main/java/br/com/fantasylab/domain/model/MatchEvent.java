package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.EventType;

/**
 * A persisted sporting event. {@code relatedPlayerId} links an assist to the scorer
 * and a substitution to the player leaving the pitch.
 */
public record MatchEvent(Long id, Long matchId, Long roundId, int sequence, int minute, EventType type,
                         Long playerId, Long clubId, Long relatedPlayerId) {
}
