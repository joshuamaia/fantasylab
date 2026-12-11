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
import br.com.fantasylab.domain.port.in.DashboardUseCase;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardUseCase dashboard;

    public DashboardController(DashboardUseCase dashboard) {
        this.dashboard = dashboard;
    }

    @Operation(summary = "Dashboard of the authenticated participant")
    @GetMapping
    public Views.DashboardView get(@AuthenticationPrincipal AuthenticatedUser user) {
        return dashboard.dashboard(user.id());
    }
}
