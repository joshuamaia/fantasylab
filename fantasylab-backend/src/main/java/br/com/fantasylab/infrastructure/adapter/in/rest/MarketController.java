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
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.PlayerFilter;
import br.com.fantasylab.domain.port.in.MarketUseCase;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/market")
@Validated
@Tag(name = "Market", description = "Search, hire and release players")
public class MarketController {

    private final MarketUseCase market;

    public MarketController(MarketUseCase market) {
        this.market = market;
    }

    @Operation(summary = "Searches players with filters, sorting and pagination")
    @GetMapping("/players")
    public Views.PageView<Views.PlayerView> search(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) Position position,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minAverage,
            @RequestParam(required = false) PlayerStatus status,
            @RequestParam(defaultValue = "false") boolean onlyValued,
            @RequestParam(defaultValue = "price") String sort,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PlayerFilter filter = new PlayerFilter(name, clubId, position, minPrice, maxPrice, minAverage, status,
                onlyValued, sort, "asc".equalsIgnoreCase(direction), page, size);
        return market.search(filter, user.id());
    }

    @GetMapping("/status")
    public Views.MarketStatusView status() {
        return market.status();
    }

    @Operation(summary = "Hires a player (debits the current price from the balance)")
    @PostMapping("/players/{playerId}/buy")
    public Views.LineupView buy(@PathVariable Long playerId, @AuthenticationPrincipal AuthenticatedUser user) {
        return market.buy(user.id(), playerId);
    }

    @Operation(summary = "Releases a player (refunds the current price)")
    @PostMapping("/players/{playerId}/sell")
    public Views.LineupView sell(@PathVariable Long playerId, @AuthenticationPrincipal AuthenticatedUser user) {
        return market.sell(user.id(), playerId);
    }

    @GetMapping("/transactions")
    public List<Views.TransactionView> transactions(@AuthenticationPrincipal AuthenticatedUser user) {
        return market.transactions(user.id());
    }
}
