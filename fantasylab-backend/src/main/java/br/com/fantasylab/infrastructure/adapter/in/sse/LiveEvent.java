package br.com.fantasylab.infrastructure.adapter.in.sse;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;

/**
 * Real-time event envelope: unique id, type, round id, timestamp and payload.
 * {@code audienceUserId} restricts private events to a single user and is never serialized.
 */
public record LiveEvent(String id, String type, Long roundId, Instant timestamp, Object payload,
                        @JsonIgnore Long audienceUserId) {

    @JsonIgnore
    public long sequence() {
        return Long.parseLong(id);
    }

    public boolean visibleTo(Long userId) {
        return audienceUserId == null || audienceUserId.equals(userId);
    }
}
