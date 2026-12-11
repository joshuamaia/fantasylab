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
import br.com.fantasylab.domain.port.in.TeamUseCase;

@RestController
@RequestMapping("/api/teams")
@Tag(name = "Teams", description = "Fantasy teams")
public class TeamController {

    private final TeamUseCase teams;

    public TeamController(TeamUseCase teams) {
        this.teams = teams;
    }

    @GetMapping
    public List<Views.TeamView> all() {
        return teams.all();
    }

    @GetMapping("/me")
    public Views.TeamView mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return teams.myTeam(user.id());
    }

    @PutMapping("/me")
    public Views.TeamView rename(@AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody Requests.RenameTeamRequest request) {
        return teams.rename(user.id(), request.name());
    }
}
