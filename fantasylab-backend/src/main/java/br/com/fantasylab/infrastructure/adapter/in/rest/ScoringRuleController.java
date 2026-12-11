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
import br.com.fantasylab.domain.model.ScoringRule;
import br.com.fantasylab.domain.port.in.ScoringRuleUseCase;

@RestController
@RequestMapping("/api/scoring-rules")
@Tag(name = "Scoring rules")
public class ScoringRuleController {

    private final ScoringRuleUseCase rules;

    public ScoringRuleController(ScoringRuleUseCase rules) {
        this.rules = rules;
    }

    @GetMapping
    public List<Views.ScoringRuleView> current() {
        return rules.current();
    }

    @Operation(summary = "Rules snapshot used by a given round")
    @GetMapping("/rounds/{number}")
    public List<Views.ScoringRuleView> snapshot(@PathVariable int number) {
        return rules.snapshot(number);
    }

    @Operation(summary = "Updates the scoring rules (admin, only while no round is in progress)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping
    public List<Views.ScoringRuleView> update(@Valid @RequestBody Requests.UpdateScoringRulesRequest request) {
        return rules.update(request.rules().stream().map(r -> new ScoringRule(r.eventType(), r.points())).toList());
    }
}
