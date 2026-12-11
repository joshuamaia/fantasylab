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
import br.com.fantasylab.domain.port.in.SimulationUseCase;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/simulations")
@Tag(name = "Simulations", description = "Round simulation (asynchronous) and live state")
public class SimulationController {

    private final SimulationUseCase simulations;

    public SimulationController(SimulationUseCase simulations) {
        this.simulations = simulations;
    }

    @Operation(summary = "Starts the simulation of the current round (admin). Returns immediately.")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Views.ExecutionView start(@Valid @RequestBody Requests.StartSimulationRequest request,
                                     @AuthenticationPrincipal AuthenticatedUser user) {
        return simulations.start(request.speed(), user.username());
    }

    @Operation(summary = "Resumes an interrupted simulation from the last persisted minute (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/resume")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Views.ExecutionView resume(@PathVariable Long id,
                                      @RequestBody(required = false) Requests.ResumeSimulationRequest request) {
        return simulations.resume(id, request == null ? null : request.speed());
    }

    @Operation(summary = "Current state of the live round (used to recover after reconnecting)")
    @GetMapping("/live")
    public Views.LiveStateView live(@AuthenticationPrincipal AuthenticatedUser user) {
        return simulations.liveState(user.id());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<Views.ExecutionView> executions() {
        return simulations.executions();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public Views.ExecutionView execution(@PathVariable Long id) {
        return simulations.execution(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/errors")
    public List<Views.SimulationErrorView> errors() {
        return simulations.errors();
    }
}
