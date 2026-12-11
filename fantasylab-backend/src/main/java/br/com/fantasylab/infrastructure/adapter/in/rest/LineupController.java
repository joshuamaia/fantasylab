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
import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.port.in.LineupUseCase;

@RestController
@Tag(name = "Lineups", description = "Formation, captain and confirmation")
public class LineupController {

    private final LineupUseCase lineups;

    public LineupController(LineupUseCase lineups) {
        this.lineups = lineups;
    }

    @GetMapping("/api/formations")
    public List<Views.FormationView> formations() {
        return lineups.formations();
    }

    @GetMapping("/api/lineups/me")
    public Views.LineupView current(@AuthenticationPrincipal AuthenticatedUser user) {
        return lineups.current(user.id());
    }

    @Operation(summary = "Changes the formation, keeping compatible players and reporting adjustments")
    @PutMapping("/api/lineups/me/formation")
    public Views.LineupView formation(@AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody Requests.FormationRequest request) {
        return lineups.changeFormation(user.id(), Formation.fromLabel(request.formation()));
    }

    @PutMapping("/api/lineups/me/captain")
    public Views.LineupView captain(@AuthenticationPrincipal AuthenticatedUser user,
                                    @Valid @RequestBody Requests.CaptainRequest request) {
        return lineups.chooseCaptain(user.id(), request.playerId());
    }

    @Operation(summary = "Confirms a complete and valid lineup for the next round")
    @PostMapping("/api/lineups/me/confirm")
    public Views.LineupView confirm(@AuthenticationPrincipal AuthenticatedUser user) {
        return lineups.confirm(user.id());
    }

    @Operation(summary = "Saves the lineup as a draft (it will not take part in the round)")
    @PostMapping("/api/lineups/me/draft")
    public Views.LineupView draft(@AuthenticationPrincipal AuthenticatedUser user) {
        return lineups.saveDraft(user.id());
    }
}
