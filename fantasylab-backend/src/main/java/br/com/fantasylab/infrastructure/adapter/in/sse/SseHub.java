package br.com.fantasylab.infrastructure.adapter.in.sse;

import br.com.fantasylab.domain.port.out.LiveEventPublisherPort;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Server-Sent Events hub. Events are dispatched only after the producing transaction commits,
 * kept in a bounded replay buffer (Last-Event-ID recovery) and filtered per user for private
 * payloads. A heartbeat keeps idle connections alive through proxies.
 */
@Component
public class SseHub implements LiveEventPublisherPort {

    static final int BUFFER_SIZE = 2000;
    static final long EMITTER_TIMEOUT_MS = 30 * 60 * 1000L;

    private static final Logger log = LoggerFactory.getLogger(SseHub.class);

    private record Client(String id, Long userId, SseEmitter emitter) {
    }

    private final Map<String, Client> clients = new ConcurrentHashMap<>();
    private final Deque<LiveEvent> buffer = new ArrayDeque<>();
    private final AtomicLong sequence = new AtomicLong(System.currentTimeMillis() * 1000);

    @Override
    public void publish(String type, Long roundId, Object payload) {
        dispatchAfterCommit(type, roundId, payload, null);
    }

    @Override
    public void publishToUser(Long userId, String type, Long roundId, Object payload) {
        dispatchAfterCommit(type, roundId, payload, userId);
    }

    private void dispatchAfterCommit(String type, Long roundId, Object payload, Long audience) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatch(type, roundId, payload, audience);
                }
            });
        } else {
            dispatch(type, roundId, payload, audience);
        }
    }

    void dispatch(String type, Long roundId, Object payload, Long audience) {
        LiveEvent event = new LiveEvent(String.valueOf(sequence.incrementAndGet()), type, roundId, Instant.now(),
                payload, audience);
        synchronized (buffer) {
            buffer.addLast(event);
            while (buffer.size() > BUFFER_SIZE) {
                buffer.removeFirst();
            }
        }
        clients.values().forEach(client -> {
            if (event.visibleTo(client.userId())) {
                send(client, event);
            }
        });
    }

    /** Opens a stream for the user, replaying buffered events newer than {@code lastEventId}. */
    public SseEmitter subscribe(Long userId, String lastEventId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        Client client = new Client(UUID.randomUUID().toString(), userId, emitter);
        emitter.onCompletion(() -> clients.remove(client.id()));
        emitter.onTimeout(() -> {
            clients.remove(client.id());
            emitter.complete();
        });
        emitter.onError(e -> clients.remove(client.id()));
        clients.put(client.id(), client);

        long last = parse(lastEventId);
        List<LiveEvent> replay = new ArrayList<>();
        synchronized (buffer) {
            for (LiveEvent e : buffer) {
                if (e.sequence() > last && last > 0 && e.visibleTo(userId)) {
                    replay.add(e);
                }
            }
        }
        sendRaw(client, SseEmitter.event().name("CONNECTED").id(String.valueOf(sequence.get()))
                .data(Map.of("clientId", client.id(), "replayed", replay.size(), "serverTime", Instant.now()),
                        MediaType.APPLICATION_JSON).reconnectTime(3000));
        replay.forEach(e -> send(client, e));
        return emitter;
    }

    @Scheduled(fixedRateString = "${fantasylab.sse.heartbeat-ms:15000}")
    public void heartbeat() {
        clients.values().forEach(client -> sendRaw(client, SseEmitter.event().comment("heartbeat " + Instant.now())));
    }

    public int connectedClients() {
        return clients.size();
    }

    private void send(Client client, LiveEvent event) {
        sendRaw(client, SseEmitter.event().id(event.id()).name(event.type()).data(event, MediaType.APPLICATION_JSON));
    }

    private void sendRaw(Client client, SseEmitter.SseEventBuilder builder) {
        try {
            synchronized (client.emitter()) {
                client.emitter().send(builder);
            }
        } catch (IOException | IllegalStateException e) {
            clients.remove(client.id());
            log.debug("SSE client {} disconnected: {}", client.id(), e.getMessage());
        }
    }

    private long parse(String lastEventId) {
        try {
            return lastEventId == null ? 0 : Long.parseLong(lastEventId.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @PreDestroy
    public void shutdown() {
        clients.values().forEach(c -> {
            try {
                c.emitter().complete();
            } catch (Exception ignored) {
                // closing on shutdown
            }
        });
        clients.clear();
    }
}
