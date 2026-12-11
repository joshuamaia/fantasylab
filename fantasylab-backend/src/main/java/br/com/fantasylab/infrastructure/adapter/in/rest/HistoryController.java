package br.com.fantasylab.infrastructure.adapter.in.rest;

import br.com.fantasylab.application.dto.Requests;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import br.com.fantasylab.domain.port.in.HistoryQueryUseCase;

@RestController
@RequestMapping("/api/history")
@Tag(name = "History", description = "Immutable history based on snapshots")
public class HistoryController {

    private final HistoryQueryUseCase history;

    public HistoryController(HistoryQueryUseCase history) {
        this.history = history;
    }

    @Operation(summary = "Previous lineups of the authenticated participant (frozen snapshots)")
    @GetMapping("/lineups")
    public List<Views.LineupHistoryView> lineups(@AuthenticationPrincipal AuthenticatedUser user) {
        return history.lineups(user.id());
    }

    @Operation(summary = "Points, ranking position and patrimony per round")
    @GetMapping("/rounds")
    public List<Views.TeamRoundHistoryView> rounds(@AuthenticationPrincipal AuthenticatedUser user) {
        return history.teamRounds(user.id());
    }

    @GetMapping("/scores")
    public List<Views.PlayerRoundScoreLine> scores(@RequestParam int round) {
        return history.playerScores(round);
    }

    @GetMapping("/events")
    public Views.PageView<Views.EventView> events(@RequestParam(required = false) Integer round,
                                                  @RequestParam(required = false) Long matchId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "50") int size) {
        return history.events(round, matchId, page, size);
    }

    @GetMapping("/prices/{playerId}")
    public List<Views.PricePointView> prices(@PathVariable Long playerId) {
        return history.prices(playerId);
    }

    @GetMapping("/results")
    public List<Views.MatchView> results() {
        return history.results();
    }
}
