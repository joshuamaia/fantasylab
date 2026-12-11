package br.com.fantasylab.application.dto;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Validated input DTOs of the REST API. */
public final class Requests {

    private Requests() {
    }

    public record LoginRequest(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 100) String password) {
    }

    public record RenameTeamRequest(@NotBlank @Size(min = 3, max = 40) String name) {
    }

    public record FormationRequest(@NotBlank @Pattern(regexp = "4-3-3|4-4-2|3-5-2|3-4-3|5-3-2|F_\\d_\\d_\\d")
                                   String formation) {
    }

    public record CaptainRequest(@NotNull Long playerId) {
    }

    public record StartSimulationRequest(@NotNull SimulationSpeed speed) {
    }

    public record ResumeSimulationRequest(SimulationSpeed speed) {
    }

    public record ScoringRuleItem(@NotNull EventType eventType,
                                  @NotNull @DecimalMin("-50.0") @DecimalMax("50.0") BigDecimal points) {
    }

    public record UpdateScoringRulesRequest(@NotEmpty @Valid List<ScoringRuleItem> rules) {
    }

    public record ResetRequest(@NotBlank String confirmation) {
    }
}
