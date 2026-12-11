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
import br.com.fantasylab.domain.port.in.HistoryQueryUseCase;

@RestController
@RequestMapping("/api/players")
@Tag(name = "Players")
public class PlayerController {

    private final ChampionshipQueryUseCase query;
    private final HistoryQueryUseCase history;

    public PlayerController(ChampionshipQueryUseCase query, HistoryQueryUseCase history) {
        this.query = query;
        this.history = history;
    }

    @Operation(summary = "Player details: attributes, price history and round scores")
    @GetMapping("/{id}")
    public Views.PlayerDetailView get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return query.player(id, user.id());
    }

    @GetMapping("/{id}/prices")
    public List<Views.PricePointView> prices(@PathVariable Long id) {
        return history.prices(id);
    }
}
