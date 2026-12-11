package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.seed.DemoDataService;
import br.com.fantasylab.application.usecase.simulation.LiveEventTypes;
import br.com.fantasylab.application.usecase.simulation.SimulationService;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.port.in.AdminUseCase;
import br.com.fantasylab.domain.port.in.ChampionshipQueryUseCase;
import br.com.fantasylab.domain.port.in.MarketUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import br.com.fantasylab.domain.port.out.DemoDataPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LiveEventPublisherPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class AdminService implements AdminUseCase {

    public static final String RESET_CONFIRMATION = "RESET";

    private final ChampionshipRepositoryPort championships;
    private final SimulationExecutionRepositoryPort executions;
    private final UserRepositoryPort users;
    private final FantasyTeamRepositoryPort teams;
    private final ClubRepositoryPort clubs;
    private final PlayerRepositoryPort players;
    private final MatchRepositoryPort matches;
    private final ChampionshipQueryUseCase championshipQuery;
    private final MarketUseCase market;
    private final SimulationService simulationService;
    private final DemoDataPort demoData;
    private final DemoDataService demoDataService;
    private final LiveEventPublisherPort publisher;

    public AdminService(ChampionshipRepositoryPort championships, SimulationExecutionRepositoryPort executions,
                        UserRepositoryPort users, FantasyTeamRepositoryPort teams, ClubRepositoryPort clubs,
                        PlayerRepositoryPort players, MatchRepositoryPort matches,
                        ChampionshipQueryUseCase championshipQuery, MarketUseCase market,
                        SimulationService simulationService, DemoDataPort demoData, DemoDataService demoDataService,
                        LiveEventPublisherPort publisher) {
        this.championships = championships;
        this.executions = executions;
        this.users = users;
        this.teams = teams;
        this.clubs = clubs;
        this.players = players;
        this.matches = matches;
        this.championshipQuery = championshipQuery;
        this.market = market;
        this.simulationService = simulationService;
        this.demoData = demoData;
        this.demoDataService = demoDataService;
        this.publisher = publisher;
    }

    @Override
    @Transactional(readOnly = true)
    public Views.AdminOverviewView overview() {
        List<Views.ExecutionView> list = simulationService.executions();
        Views.ExecutionView active = list.stream()
                .filter(e -> e.status() == SimulationStatus.RUNNING || e.status().isResumable())
                .findFirst().orElse(null);
        boolean running = !executions.findByStatus(SimulationStatus.RUNNING).isEmpty();
        List<Views.SimulationSpeedView> speeds = Arrays.stream(SimulationSpeed.values())
                .filter(s -> s != SimulationSpeed.INSTANT)
                .map(s -> new Views.SimulationSpeedView(s, s.approximateSeconds())).toList();
        return new Views.AdminOverviewView(championshipQuery.current(), active, list, users.findAll().size(),
                teams.findAll().size(), clubs.count(), players.findAll().size(), matches.countEvents(), !running,
                speeds);
    }

    @Override
    @Transactional
    public Views.MarketStatusView openMarket() {
        return changeMarket(true);
    }

    @Override
    @Transactional
    public Views.MarketStatusView closeMarket() {
        return changeMarket(false);
    }

    private Views.MarketStatusView changeMarket(boolean open) {
        Championship c = championships.findCurrentForUpdate().orElseThrow();
        Round round = championships.findRound(c.getId(), c.getCurrentRound()).orElseThrow();
        if (round.getStatus() != RoundStatus.OPEN) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN,
                    "The market can only be changed while the current round is open");
        }
        if (open) {
            c.openMarket();
        } else {
            c.closeMarket();
        }
        championships.save(c);
        publisher.publish(LiveEventTypes.MARKET_STATUS_CHANGED, round.getId(), Map.of("marketOpen", open));
        return market.status();
    }

    @Override
    public void resetDemoData(String confirmation) {
        if (!RESET_CONFIRMATION.equals(confirmation)) {
            throw new BusinessException(ErrorCode.RESET_CONFIRMATION_REQUIRED,
                    "Type " + RESET_CONFIRMATION + " to confirm the reset");
        }
        if (!executions.findByStatus(SimulationStatus.RUNNING).isEmpty()) {
            throw new BusinessException(ErrorCode.RESET_NOT_ALLOWED,
                    "The demo data cannot be reset while a simulation is running");
        }
        demoData.wipeAll();
        demoDataService.seedIfEmpty();
    }
}
