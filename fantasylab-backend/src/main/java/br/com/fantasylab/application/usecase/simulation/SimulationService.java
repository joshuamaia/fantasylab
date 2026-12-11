package br.com.fantasylab.application.usecase.simulation;

import br.com.fantasylab.application.usecase.RankingService;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.SnapshotPlayer;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.port.in.SimulationUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupSnapshotRepositoryPort;
import br.com.fantasylab.domain.port.out.LiveEventPublisherPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoringRuleRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationSchedulerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Starts and resumes round simulations. Starting a round closes the market, snapshots the
 * scoring rules and freezes every confirmed lineup; the ticks then run asynchronously.
 */
@Service
public class SimulationService implements SimulationUseCase {

    private final ChampionshipRepositoryPort championships;
    private final SimulationExecutionRepositoryPort executions;
    private final ScoringRuleRepositoryPort scoringRules;
    private final LineupRepositoryPort lineups;
    private final LineupSnapshotRepositoryPort snapshots;
    private final PlayerRepositoryPort players;
    private final MatchRepositoryPort matches;
    private final ScoreRepositoryPort scores;
    private final FantasyTeamRepositoryPort teams;
    private final SimulationSchedulerPort scheduler;
    private final LiveEventPublisherPort publisher;
    private final ClockPort clock;
    private final ViewAssembler assembler;
    private final RankingService rankingService;

    public SimulationService(ChampionshipRepositoryPort championships, SimulationExecutionRepositoryPort executions,
                             ScoringRuleRepositoryPort scoringRules, LineupRepositoryPort lineups,
                             LineupSnapshotRepositoryPort snapshots, PlayerRepositoryPort players,
                             MatchRepositoryPort matches, ScoreRepositoryPort scores, FantasyTeamRepositoryPort teams,
                             SimulationSchedulerPort scheduler, LiveEventPublisherPort publisher, ClockPort clock,
                             ViewAssembler assembler, RankingService rankingService) {
        this.championships = championships;
        this.executions = executions;
        this.scoringRules = scoringRules;
        this.lineups = lineups;
        this.snapshots = snapshots;
        this.players = players;
        this.matches = matches;
        this.scores = scores;
        this.teams = teams;
        this.scheduler = scheduler;
        this.publisher = publisher;
        this.clock = clock;
        this.assembler = assembler;
        this.rankingService = rankingService;
    }

    @Override
    @Transactional
    public Views.ExecutionView start(SimulationSpeed speed, String startedBy) {
        SimulationExecution execution = startRound(speed, startedBy);
        scheduler.schedule(execution.getId(), execution.getSpeed().tickMillis());
        return executionView(execution);
    }

    /** Prepares a round for simulation without scheduling ticks (also used by the demo seeder). */
    @Transactional
    public SimulationExecution startRound(SimulationSpeed speed, String startedBy) {
        Championship championship = championships.findCurrentForUpdate()
                .orElseThrow(() -> new NotFoundException("Championship", "current"));
        Round round = championships.findRound(championship.getId(), championship.getCurrentRound())
                .orElseThrow(() -> new NotFoundException("Round", championship.getCurrentRound()));
        if (!executions.findByStatus(SimulationStatus.RUNNING).isEmpty()) {
            throw new BusinessException(ErrorCode.SIMULATION_ALREADY_RUNNING, "A simulation is already running");
        }
        if (round.getStatus() == RoundStatus.FINISHED) {
            throw new BusinessException(ErrorCode.CHAMPIONSHIP_FINISHED, "The championship is finished");
        }
        if (executions.findByRound(round.getId()).isPresent() || round.getStatus() == RoundStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.ROUND_ALREADY_PROCESSED,
                    "Round " + round.getNumber() + " already has a simulation", Map.of("round", round.getNumber()));
        }
        if (round.getStatus() != RoundStatus.OPEN) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN, "Round " + round.getNumber() + " is not open");
        }

        // 1. close the market
        championship.closeMarket();
        championships.save(championship);
        round.start(clock.now());
        championships.saveRound(round);

        // 2. register the scoring rules in force
        if (scoringRules.findSnapshot(round.getId()).isEmpty()) {
            scoringRules.saveSnapshot(round.getId(), scoringRules.findCurrent());
        }

        // 3. validate and freeze confirmed lineups
        Map<Long, Player> playerById = ViewAssembler.byId(players.findAll());
        int frozen = 0;
        for (Lineup lineup : lineups.findAll()) {
            if (!lineup.isValidForRound() || snapshots.exists(round.getId(), lineup.getTeamId())) {
                continue;
            }
            List<SnapshotPlayer> snapshotPlayers = lineup.getPlayers().stream().map(lp -> {
                Player p = playerById.get(lp.playerId());
                return new SnapshotPlayer(p.getId(), p.getName(), p.getClubId(), p.getPosition(), p.getPrice());
            }).toList();
            BigDecimal value = Money.scale(snapshotPlayers.stream().map(SnapshotPlayer::price)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            snapshots.save(new LineupSnapshot(null, round.getId(), lineup.getTeamId(), lineup.getFormation(),
                    lineup.getCaptainId(), value, snapshotPlayers));
            frozen++;
        }

        // 4. kick off every match of the round
        List<Match> roundMatches = matches.findByRound(round.getId());
        roundMatches.forEach(Match::start);
        matches.saveAll(roundMatches);

        SimulationExecution execution;
        try {
            execution = executions.save(SimulationExecution.start(round.getId(), speed, startedBy, clock.now()));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ROUND_ALREADY_PROCESSED, "Round already being simulated");
        }

        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        publisher.publish(LiveEventTypes.MARKET_STATUS_CHANGED, round.getId(), Map.of("marketOpen", false));
        publisher.publish(LiveEventTypes.ROUND_STARTED, round.getId(), Map.of("roundNumber", round.getNumber(),
                "executionId", execution.getId(), "speed", speed.name(), "lineupsFrozen", frozen));
        roundMatches.forEach(m -> publisher.publish(LiveEventTypes.MATCH_STARTED, round.getId(),
                assembler.match(m, round.getNumber(), clubs)));
        return execution;
    }

    @Override
    @Transactional
    public Views.ExecutionView resume(Long executionId, SimulationSpeed speed) {
        SimulationExecution execution = executions.findById(executionId)
                .orElseThrow(() -> new NotFoundException("SimulationExecution", executionId));
        if (!execution.getStatus().isResumable() || scheduler.isScheduled(executionId)) {
            throw new BusinessException(ErrorCode.SIMULATION_NOT_RESUMABLE,
                    "Simulation " + executionId + " cannot be resumed (" + execution.getStatus() + ")");
        }
        if (!executions.findByStatus(SimulationStatus.RUNNING).isEmpty()) {
            throw new BusinessException(ErrorCode.SIMULATION_ALREADY_RUNNING, "A simulation is already running");
        }
        execution.resume(speed, clock.now());
        SimulationExecution saved = executions.save(execution);
        scheduler.schedule(saved.getId(), saved.getSpeed().tickMillis());
        return executionView(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Views.LiveStateView liveState(Long userId) {
        Championship championship = championships.findCurrent()
                .orElseThrow(() -> new NotFoundException("Championship", "current"));
        Optional<SimulationExecution> latest = executions.findRecent(1).stream().findFirst();
        // The live center shows the round of the latest simulation (running or just finished).
        Round round = latest.flatMap(e -> championships.findRoundById(e.getRoundId()))
                .orElseGet(() -> championships.findRound(championship.getId(), championship.getCurrentRound())
                        .orElseThrow());
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        List<Player> allPlayers = players.findAll();
        Map<Long, Player> playerById = ViewAssembler.byId(allPlayers);
        List<Views.MatchView> matchViews = matches.findByRound(round.getId()).stream()
                .map(m -> assembler.match(m, round.getNumber(), clubs)).toList();
        List<Views.EventView> feed = matches.findRecentEventsByRound(round.getId(), SimulationTickService.HIGHLIGHTS, 60)
                .stream().map(e -> assembler.event(e, round.getNumber(), playerById, clubs)).toList();

        BigDecimal myPoints = null;
        List<Views.LineupPlayerView> myPlayers = List.of();
        Optional<FantasyTeam> team = teams.findByUserId(userId);
        if (team.isPresent()) {
            Optional<LineupSnapshot> snapshot = snapshots.findByRoundAndTeam(round.getId(), team.get().getId());
            if (snapshot.isPresent()) {
                Map<Long, BigDecimal> points = scores.findPlayerScoresByRound(round.getId()).stream()
                        .collect(Collectors.toMap(PlayerScore::playerId, PlayerScore::points));
                myPoints = scores.findTeamScoresByRound(round.getId()).stream()
                        .filter(ts -> ts.teamId().equals(team.get().getId())).map(TeamScore::points)
                        .findFirst().orElse(Money.ZERO);
                List<Views.LineupPlayerView> list = new ArrayList<>();
                for (SnapshotPlayer sp : snapshot.get().players()) {
                    Player p = playerById.get(sp.playerId());
                    list.add(new Views.LineupPlayerView(assembler.player(p, clubs, null),
                            points.getOrDefault(sp.playerId(), Money.ZERO),
                            sp.playerId().equals(snapshot.get().captainId())));
                }
                list.sort(Comparator.comparing((Views.LineupPlayerView v) -> v.player().position()));
                myPlayers = list;
            }
        }
        Views.RankingView ranking = round.getStatus() == RoundStatus.IN_PROGRESS
                ? rankingService.general(userId) : rankingService.round(round.getNumber(), userId);
        SimulationExecution execution = latest.filter(e -> e.getRoundId().equals(round.getId())).orElse(null);
        return new Views.LiveStateView(execution == null ? null : execution.getId(), round.getId(), round.getNumber(),
                round.getStatus(), execution == null ? null : execution.getStatus(),
                execution == null ? null : execution.getSpeed(), execution == null ? 0 : execution.getCurrentMinute(),
                execution == null ? 0 : execution.progressPercent(), matchViews, feed, myPoints, myPlayers, ranking,
                clock.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.ExecutionView> executions() {
        return executions.findRecent(50).stream().map(this::executionView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Views.ExecutionView execution(Long executionId) {
        return executionView(executions.findById(executionId)
                .orElseThrow(() -> new NotFoundException("SimulationExecution", executionId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Views.SimulationErrorView> errors() {
        return executions.findErrors(100).stream().map(e -> new Views.SimulationErrorView(e.id(), e.executionId(),
                championships.findRoundById(e.roundId()).map(Round::getNumber).orElse(null), e.message(),
                e.occurredAt())).toList();
    }

    public Views.ExecutionView executionView(SimulationExecution e) {
        int roundNumber = championships.findRoundById(e.getRoundId()).map(Round::getNumber).orElse(0);
        return new Views.ExecutionView(e.getId(), e.getRoundId(), roundNumber, e.getStatus(), e.getSpeed(),
                e.getCurrentMinute(), e.progressPercent(), e.getStartedAt(), e.getFinishedAt(), e.getLastProgressAt(),
                e.getErrorMessage(), e.getAttempts(), e.getStartedBy(), matches.countEventsByRound(e.getRoundId()));
    }
}
