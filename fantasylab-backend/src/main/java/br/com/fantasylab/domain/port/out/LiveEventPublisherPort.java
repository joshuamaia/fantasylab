package br.com.fantasylab.domain.port.out;

/** Publishes real-time events (implemented with Server-Sent Events). */
public interface LiveEventPublisherPort {

    /** Publishes to every connected user once the current transaction commits. */
    void publish(String type, Long roundId, Object payload);

    /** Publishes only to the given user (private data such as the team score breakdown). */
    void publishToUser(Long userId, String type, Long roundId, Object payload);
}
