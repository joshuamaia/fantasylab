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
import br.com.fantasylab.domain.port.in.AdminUseCase;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Administrative operations")
public class AdminController {

    private final AdminUseCase admin;

    public AdminController(AdminUseCase admin) {
        this.admin = admin;
    }

    @GetMapping("/overview")
    public Views.AdminOverviewView overview() {
        return admin.overview();
    }

    @PostMapping("/market/open")
    public Views.MarketStatusView openMarket() {
        return admin.openMarket();
    }

    @PostMapping("/market/close")
    public Views.MarketStatusView closeMarket() {
        return admin.closeMarket();
    }

    @Operation(summary = "Deletes everything and reloads the demo data. Requires confirmation = RESET.")
    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody Requests.ResetRequest request) {
        admin.resetDemoData(request.confirmation());
    }
}
