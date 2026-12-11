package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.LineupViewBuilder;
import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.enums.TransactionType;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.LineupPlayer;
import br.com.fantasylab.domain.model.MarketTransaction;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerFilter;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.port.in.MarketUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.MarketTransactionRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Market: search players, hire (debit balance) and release (refund current price). */
@Service
@Transactional
public class MarketService implements MarketUseCase {

    private final PlayerRepositoryPort players;
    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final MarketTransactionRepositoryPort transactions;
    private final ChampionshipRepositoryPort championships;
    private final SimulationExecutionRepositoryPort executions;
    private final TeamContext context;
    private final LineupViewBuilder lineupViews;
    private final ViewAssembler assembler;
    private final ClockPort clock;

    public MarketService(PlayerRepositoryPort players, FantasyTeamRepositoryPort teams, LineupRepositoryPort lineups,
                         MarketTransactionRepositoryPort transactions, ChampionshipRepositoryPort championships,
                         SimulationExecutionRepositoryPort executions, TeamContext context,
                         LineupViewBuilder lineupViews, ViewAssembler assembler, ClockPort clock) {
        this.players = players;
        this.teams = teams;
        this.lineups = lineups;
        this.transactions = transactions;
        this.championships = championships;
        this.executions = executions;
        this.context = context;
        this.lineupViews = lineupViews;
        this.assembler = assembler;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Views.PageView<Views.PlayerView> search(PlayerFilter filter, Long userId) {
        Set<Long> mine = teams.findByUserId(userId)
                .flatMap(t -> lineups.findByTeamId(t.getId()))
                .map(l -> (Set<Long>) new HashSet<>(l.playerIds()))
                .orElse(Set.of());
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        return assembler.page(players.search(filter), p -> assembler.player(p, clubs, mine));
    }

    @Override
    @Transactional(readOnly = true)
    public Views.MarketStatusView status() {
        Championship c = context.championship();
        RoundStatus roundStatus = championships.findRound(c.getId(), c.getCurrentRound())
                .map(Round::getStatus).orElse(RoundStatus.FINISHED);
        boolean running = !executions.findByStatus(SimulationStatus.RUNNING).isEmpty();
        return new Views.MarketStatusView(c.isMarketOpen(), c.getCurrentRound(), c.getTotalRounds(), roundStatus,
                running);
    }

    @Override
    public Views.LineupView buy(Long userId, Long playerId) {
        Championship championship = context.lockedChampionshipWithOpenMarket();
        FantasyTeam team = context.team(userId);
        Lineup lineup = context.lineup(team);
        Player player = players.findById(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));

        lineup.addPlayer(player);
        team.debit(player.getPrice());

        FantasyTeam savedTeam = teams.save(team);
        Lineup savedLineup = lineups.save(lineup);
        transactions.save(new MarketTransaction(null, team.getId(), player.getId(), championship.getCurrentRound(),
                TransactionType.BUY, player.getPrice(), savedTeam.getBalance(), clock.now()));
        return lineupViews.build(savedTeam, savedLineup, championship);
    }

    @Override
    public Views.LineupView sell(Long userId, Long playerId) {
        Championship championship = context.lockedChampionshipWithOpenMarket();
        FantasyTeam team = context.team(userId);
        Lineup lineup = context.lineup(team);
        LineupPlayer removed = lineup.removePlayer(playerId);
        Player player = players.findById(removed.playerId())
                .orElseThrow(() -> new NotFoundException("Player", playerId));

        // The current (possibly re-valued) price is refunded.
        team.credit(player.getPrice());

        FantasyTeam savedTeam = teams.save(team);
        Lineup savedLineup = lineups.save(lineup);
        transactions.save(new MarketTransaction(null, team.getId(), player.getId(), championship.getCurrentRound(),
                TransactionType.SELL, player.getPrice(), savedTeam.getBalance(), clock.now()));
        return lineupViews.build(savedTeam, savedLineup, championship);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.TransactionView> transactions(Long userId) {
        FantasyTeam team = context.team(userId);
        List<MarketTransaction> list = transactions.findByTeam(team.getId(), 100);
        Map<Long, Player> byId = players.findByIds(list.stream().map(MarketTransaction::playerId).distinct().toList())
                .stream().collect(Collectors.toMap(Player::getId, Function.identity()));
        return list.stream().map(t -> new Views.TransactionView(t.id(), t.playerId(),
                byId.containsKey(t.playerId()) ? byId.get(t.playerId()).getName() : null, t.type(), t.price(),
                t.balanceAfter(), t.roundNumber(), t.createdAt())).toList();
    }
}
