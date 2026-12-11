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
import br.com.fantasylab.domain.port.in.RankingQueryUseCase;

@RestController
@RequestMapping("/api/rankings")
@Tag(name = "Rankings", description = "Round, general and patrimony rankings")
public class RankingController {

    private final RankingQueryUseCase rankings;

    public RankingController(RankingQueryUseCase rankings) {
        this.rankings = rankings;
    }

    @Operation(summary = "General ranking (live while a round is in progress)")
    @GetMapping("/general")
    public Views.RankingView general(@AuthenticationPrincipal AuthenticatedUser user) {
        return rankings.general(user.id());
    }

    @GetMapping("/round")
    public Views.RankingView round(@RequestParam(required = false) Integer round,
                                   @AuthenticationPrincipal AuthenticatedUser user) {
        return rankings.round(round, user.id());
    }

    @GetMapping("/patrimony")
    public Views.RankingView patrimony(@AuthenticationPrincipal AuthenticatedUser user) {
        return rankings.patrimony(user.id());
    }
}
