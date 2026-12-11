package br.com.fantasylab.application;

import br.com.fantasylab.application.usecase.MarketService;
import br.com.fantasylab.application.usecase.support.LineupViewBuilder;
import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.TestData;
import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.MarketTransactionRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarketServiceTest {

    @Mock PlayerRepositoryPort players;
    @Mock FantasyTeamRepositoryPort teams;
    @Mock LineupRepositoryPort lineups;
    @Mock MarketTransactionRepositoryPort transactions;
    @Mock ChampionshipRepositoryPort championships;
    @Mock SimulationExecutionRepositoryPort executions;
    @Mock LineupViewBuilder lineupViews;
    @Mock ViewAssembler assembler;

    private MarketService service;
    private final FantasyTeam team = new FantasyTeam(1L, 7L, "Team", new BigDecimal("10.00"), BigDecimal.ZERO,
            BigDecimal.ZERO, 0L);

    @BeforeEach
    void setUp() {
        TeamContext context = new TeamContext(teams, lineups, championships);
        ClockPort clock = Instant::now;
        service = new MarketService(players, teams, lineups, transactions, championships, executions, context,
                lineupViews, assembler, clock);
    }

    private void championship(boolean marketOpen) {
        when(championships.findCurrentForUpdate()).thenReturn(Optional.of(
                new Championship(1L, "Liga", 2026, 38, 4, marketOpen, 1L, 0L)));
    }

    @Test
    @DisplayName("changes are blocked while the market is closed")
    void marketClosed() {
        championship(false);
        assertThatThrownBy(() -> service.buy(7L, 99L))
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(ErrorCode.MARKET_CLOSED));
        assertThatThrownBy(() -> service.sell(7L, 99L))
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(ErrorCode.MARKET_CLOSED));
        verify(teams, never()).save(any());
    }

    @Test
    @DisplayName("a player above the balance is rejected with an explanatory error")
    void insufficientBalance() {
        championship(true);
        Player expensive = TestData.player(99, Position.FORWARD, "15.00");
        when(teams.findByUserId(7L)).thenReturn(Optional.of(team));
        when(lineups.findByTeamId(1L)).thenReturn(Optional.of(Lineup.empty(1L, Formation.F_4_3_3)));
        when(players.findById(99L)).thenReturn(Optional.of(expensive));
        assertThatThrownBy(() -> service.buy(7L, 99L))
                .satisfies(e -> {
                    BusinessException be = (BusinessException) e;
                    assertThat(be.getCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
                    assertThat(be.getParams()).containsKeys("required", "available");
                });
        verify(transactions, never()).save(any());
    }

    @Test
    @DisplayName("hiring debits the price and records a transaction")
    void buy() {
        championship(true);
        Player player = TestData.player(5, Position.MIDFIELDER, "4.50");
        when(teams.findByUserId(7L)).thenReturn(Optional.of(team));
        when(lineups.findByTeamId(1L)).thenReturn(Optional.of(Lineup.empty(1L, Formation.F_4_3_3)));
        when(players.findById(5L)).thenReturn(Optional.of(player));
        when(teams.save(any())).thenAnswer(i -> i.getArgument(0));
        when(lineups.save(any())).thenAnswer(i -> i.getArgument(0));
        service.buy(7L, 5L);
        assertThat(team.getBalance()).isEqualByComparingTo("5.50");
        verify(transactions).save(any());
    }
}
