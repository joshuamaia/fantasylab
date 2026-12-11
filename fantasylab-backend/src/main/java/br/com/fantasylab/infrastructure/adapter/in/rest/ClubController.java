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
@RequestMapping("/api/clubs")
@Tag(name = "Clubs", description = "Fictional clubs")
public class ClubController {

    private final ChampionshipQueryUseCase query;

    public ClubController(ChampionshipQueryUseCase query) {
        this.query = query;
    }

    @GetMapping
    public List<Views.ClubView> list() {
        return query.clubs();
    }

    @GetMapping("/{id}")
    public Views.ClubView get(@PathVariable Long id) {
        return query.club(id);
    }

    @GetMapping("/{id}/players")
    public List<Views.PlayerView> players(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return query.clubPlayers(id, user.id());
    }
}
