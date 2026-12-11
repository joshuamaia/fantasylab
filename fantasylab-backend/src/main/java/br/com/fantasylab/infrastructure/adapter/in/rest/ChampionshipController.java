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
import br.com.fantasylab.domain.port.in.ChampionshipQueryUseCase;

@RestController
@Tag(name = "Championship", description = "Calendar, results and club standings")
public class ChampionshipController {

    private final ChampionshipQueryUseCase query;

    public ChampionshipController(ChampionshipQueryUseCase query) {
        this.query = query;
    }

    @GetMapping("/api/championships/current")
    public Views.ChampionshipView current() {
        return query.current();
    }

    @Operation(summary = "Club standings (independent from the participants' ranking)")
    @GetMapping("/api/championships/current/standings")
    public List<Views.StandingView> standings() {
        return query.standings();
    }

    @GetMapping("/api/rounds")
    public List<Views.RoundView> rounds() {
        return query.rounds();
    }

    @GetMapping("/api/rounds/{number}")
    public Views.RoundView round(@PathVariable int number) {
        return query.round(number);
    }

    @GetMapping("/api/matches")
    public List<Views.MatchView> matches(@RequestParam(required = false) Integer round,
                                         @RequestParam(required = false) Long clubId) {
        return query.matches(round, clubId);
    }

    @Operation(summary = "Match details with events and player scores")
    @GetMapping("/api/matches/{id}")
    public Views.MatchDetailView match(@PathVariable Long id) {
        return query.match(id);
    }
}
