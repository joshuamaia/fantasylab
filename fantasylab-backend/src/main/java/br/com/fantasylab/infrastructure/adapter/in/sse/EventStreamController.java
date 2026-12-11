package br.com.fantasylab.infrastructure.adapter.in.sse;

import br.com.fantasylab.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Events", description = "Real-time events (Server-Sent Events)")
public class EventStreamController {

    private final SseHub hub;

    public EventStreamController(SseHub hub) {
        this.hub = hub;
    }

    @Operation(summary = "Opens the SSE stream. Authenticate with the Authorization header (never in the URL); "
            + "send Last-Event-ID to replay missed events after a reconnection.")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal AuthenticatedUser user,
                             @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId) {
        return hub.subscribe(user.id(), lastEventId);
    }
}
