package br.com.fantasylab.application.usecase.simulation;

import br.com.fantasylab.application.usecase.RankingService;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.ScoringRules;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.port.in.SimulationTickUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupSnapshotRepositoryPort;
import br.com.fantasylab.domain.port.out.LiveEventPublisherPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoringRuleRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.domain.service.MatchEngine;
import br.com.fantasylab.domain.service.MatchState;
import br.com.fantasylab.domain.service.ScoringEngine;
import br.com.fantasylab.domain.service.SeededRandom;
import br.com.fantasylab.domain.service.SimEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Advances a simulation by one tick inside a single transaction: generates the events of the
 * next minutes, updates scores, persists progress and publishes live events after commit.
 * Each tick starts from the persisted state, so a failure simply rolls the tick back and a
 * resumed simulation continues from the last committed minute without duplicates.
 */
@Service
public class SimulationTickService implements SimulationTickUseCase {

    /** Events relevant enough to appear in the live feed. */
    public static final Set<EventType> HIGHLIGHTS = EnumSet.of(EventType.GOAL, EventType.ASSIST,
            EventType.YELLOW_CARD, EventType.RED_CARD, EventType.GOALKEEPER_SAVE, EventType.PENALTY_SAVE,
            EventType.PENALTY_MISSED, EventType.OWN_GOAL, EventType.SHOT_POST, EventType.SUBSTITUTION);

    private static final Logger log = LoggerFactory.getLogger(SimulationTickService.class);

    private final SimulationExecutionRepositoryPort executions;
    private final ChampionshipRepositoryPort championships;
    private final MatchRepositoryPort matches;
    private final PlayerRepositoryPort players;
    private final ScoringRuleRepositoryPort scoringRules;
    private final LineupSnapshotRepositoryPort snapshots;
    private final ScoreRepositoryPort scores;
    private final FantasyTeamRepositoryPort teams;
    private final LiveEventPublisherPort publisher;
    private final ClockPort clock;
    private final MatchEngine engine;
    private final ScoringEngine scoringEngine;
    private final MatchStateFactory stateFactory;
    private final PlayerScoreCalculator scoreCalculator;
    private final RoundFinalizer finalizer;
    private final RankingService rankingService;
    private final ViewAssembler assembler;

    public SimulationTickService(SimulationExecutionRepositoryPort executions,
                                 ChampionshipRepositoryPort championships, MatchRepositoryPort matches,
                                 PlayerRepositoryPort players, ScoringRuleRepositoryPort scoringRules,
                                 LineupSnapshotRepositoryPort snapshots, ScoreRepositoryPort scores,
                                 FantasyTeamRepositoryPort teams, LiveEventPublisherPort publisher, ClockPort clock,
                                 MatchEngine engine, ScoringEngine scoringEngine, MatchStateFactory stateFactory,
                                 PlayerScoreCalculator scoreCalculator, RoundFinalizer finalizer,
                                 RankingService rankingService, ViewAssembler assembler) {
        this.executions = executions;
        this.championships = championships;
        this.matches = matches;
        this.players = players;
        this.scoringRules = scoringRules;
        this.snapshots = snapshots;
        this.scores = scores;
        this.teams = teams;
        this.publisher = publisher;
        this.clock = clock;
        this.engine = engine;
        this.scoringEngine = scoringEngine;
        this.stateFactory = stateFactory;
        this.scoreCalculator = scoreCalculator;
        this.finalizer = finalizer;
        this.rankingService = rankingService;
        this.assembler = assembler;
    }

    @Override
    @Transactional
    public TickResult advance(Long executionId) {
        SimulationExecution execution = executions.findById(executionId)
                .orElseThrow(() -> new NotFoundException("SimulationExecution", executionId));
        if (execution.getStatus() != SimulationStatus.RUNNING) {
            return TickResult.DONE;
        }
        Round round = championships.findRoundById(execution.getRoundId())
                .orElseThrow(() -> new NotFoundException("Round", execution.getRoundId()));
        Championship championship = championships.findCurrent().orElseThrow();
        if (round.getStatus() == RoundStatus.FINISHED) {
            execution.complete(clock.now());
            executions.save(execution);
            return TickResult.DONE;
        }
        if (execution.allMinutesPlayed()) {
            finalizer.finalizeRound(execution, round, championship);
            return TickResult.DONE;
        }
        simulateMinutes(execution, round, championship);
        return TickResult.CONTINUE;
    }

    private void simulateMinutes(SimulationExecution execution, Round round, Championship championship) {
        int from = execution.getCurrentMinute() + 1;
        int to = execution.nextMinute();
        ScoringRules rules = scoringRules.findSnapshot(round.getId()).orElseGet(scoringRules::findCurrent);
        List<Player> allPlayers = players.findAll();
        Map<Long, Player> playerById = ViewAssembler.byId(allPlayers);
        Map<Long, List<Player>> playersByClub = allPlayers.stream()
                .collect(Collectors.groupingBy(Player::getClubId));
        List<Match> roundMatches = matches.findByRound(round.getId());
        List<MatchEvent> persisted = matches.findEventsByRound(round.getId());
        Map<Long, List<MatchEvent>> eventsByMatch = persisted.stream()
                .collect(Collectors.groupingBy(MatchEvent::matchId));

        List<MatchEvent> newEvents = new ArrayList<>();
        List<MatchState> states = new ArrayList<>();
        List<Match> finishedNow = new ArrayList<>();
        for (Match match : roundMatches) {
            MatchState state = stateFactory.rebuild(championship.getSeed(), round.getNumber(), match, playersByClub,
                    eventsByMatch.getOrDefault(match.getId(), List.of()));
            if (match.getStatus() == MatchStatus.LIVE) {
                List<SimEvent> generated = new ArrayList<>();
                for (int minute = from; minute <= to; minute++) {
                    generated.addAll(engine.simulateMinute(state, minute,
                            SeededRandom.of(championship.getSeed(), round.getNumber(), match.getId(), minute)));
                }
                if (to >= SimulationExecution.FINAL_MINUTE) {
                    generated.addAll(engine.finish(state));
                    match.update(SimulationExecution.FINAL_MINUTE, state.homeGoals(), state.awayGoals());
                    match.finish();
                    finishedNow.add(match);
                } else {
                    match.update(to, state.homeGoals(), state.awayGoals());
                }
                generated.forEach(g -> newEvents.add(new MatchEvent(null, match.getId(), round.getId(), g.sequence(),
                        g.minute(), g.type(), g.playerId(), g.clubId(), g.relatedPlayerId())));
            }
            states.add(state);
        }
        matches.saveEvents(newEvents);
        matches.saveAll(roundMatches);

        Map<Long, List<MatchEvent>> eventsByPlayer = new HashMap<>();
        persisted.forEach(e -> eventsByPlayer.computeIfAbsent(e.playerId(), k -> new ArrayList<>()).add(e));
        newEvents.forEach(e -> eventsByPlayer.computeIfAbsent(e.playerId(), k -> new ArrayList<>()).add(e));
        List<PlayerScore> playerScores = scoreCalculator.compute(round.getId(), states, eventsByPlayer, rules);
        scores.upsertPlayerScores(round.getId(), playerScores);
        Map<Long, BigDecimal> pointsByPlayer = playerScores.stream()
                .collect(Collectors.toMap(PlayerScore::playerId, PlayerScore::points, (a, b) -> a));

        List<LineupSnapshot> roundSnapshots = snapshots.findByRound(round.getId());
        List<TeamScore> teamScores = roundSnapshots.stream().map(s -> new TeamScore(round.getId(), s.teamId(),
                scoringEngine.teamPoints(s.playerIds(), s.captainId(), pointsByPlayer), false)).toList();
        scores.upsertTeamScores(round.getId(), teamScores);

        execution.progress(to, clock.now());
        executions.save(execution);

        publishTick(execution, round, roundMatches, newEvents, finishedNow, playerById, playerScores,
                roundSnapshots, teamScores, pointsByPlayer);
    }

    private void publishTick(SimulationExecution execution, Round round, List<Match> roundMatches,
                             List<MatchEvent> newEvents, List<Match> finishedNow, Map<Long, Player> playerById,
                             List<PlayerScore> playerScores, List<LineupSnapshot> roundSnapshots,
                             List<TeamScore> teamScores, Map<Long, BigDecimal> pointsByPlayer) {
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        Long roundId = round.getId();
        publisher.publish(LiveEventTypes.ROUND_PROGRESS, roundId, Map.of("roundNumber", round.getNumber(),
                "minute", execution.getCurrentMinute(), "progress", execution.progressPercent()));
        for (MatchEvent e : newEvents) {
            if (HIGHLIGHTS.contains(e.type())) {
                publisher.publish(LiveEventTypes.MATCH_EVENT, roundId,
                        assembler.event(e, round.getNumber(), playerById, clubs));
            }
        }
        for (Match m : roundMatches) {
            publisher.publish(LiveEventTypes.MATCH_SCORE_UPDATED, roundId, assembler.match(m, round.getNumber(), clubs));
        }
        for (Match m : finishedNow) {
            publisher.publish(LiveEventTypes.MATCH_FINISHED, roundId, assembler.match(m, round.getNumber(), clubs));
        }
        Set<Long> touched = newEvents.stream().map(MatchEvent::playerId).collect(Collectors.toSet());
        List<Map<String, Object>> changed = playerScores.stream().filter(s -> touched.contains(s.playerId()))
                .map(s -> Map.<String, Object>of("playerId", s.playerId(), "points", s.points(),
                        "minutesPlayed", s.minutesPlayed(), "goals", s.goals(), "assists", s.assists()))
                .toList();
        if (!changed.isEmpty()) {
            publisher.publish(LiveEventTypes.PLAYER_SCORE_UPDATED, roundId, changed);
        }
        Map<Long, Long> ownerByTeam = teams.findAll().stream()
                .collect(Collectors.toMap(FantasyTeam::getId, FantasyTeam::getUserId));
        Map<Long, BigDecimal> teamPoints = new LinkedHashMap<>();
        for (TeamScore ts : teamScores) {
            teamPoints.put(ts.teamId(), ts.points());
        }
        for (LineupSnapshot snapshot : roundSnapshots) {
            Long owner = ownerByTeam.get(snapshot.teamId());
            if (owner == null) {
                continue;
            }
            List<Map<String, Object>> breakdown = snapshot.playerIds().stream()
                    .map(id -> Map.<String, Object>of("playerId", id,
                            "points", pointsByPlayer.getOrDefault(id, BigDecimal.ZERO),
                            "captain", id.equals(snapshot.captainId())))
                    .toList();
            publisher.publishToUser(owner, LiveEventTypes.TEAM_SCORE_UPDATED, roundId, Map.of(
                    "teamId", snapshot.teamId(), "points", teamPoints.getOrDefault(snapshot.teamId(), BigDecimal.ZERO),
                    "players", breakdown));
        }
        publisher.publish(LiveEventTypes.RANKING_UPDATED, roundId,
                rankingService.generalRanking(teamPoints, round.getNumber(), null));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerFailure(Long executionId, String message, boolean interrupt) {
        executions.findById(executionId).ifPresent(execution -> {
            String text = message == null ? "Unknown error" : message.substring(0, Math.min(message.length(), 2000));
            executions.saveError(executionId, execution.getRoundId(), text, clock.now());
            if (interrupt && execution.getStatus() == SimulationStatus.RUNNING) {
                execution.interrupt(text);
                executions.save(execution);
                publisher.publish(LiveEventTypes.SIMULATION_INTERRUPTED, execution.getRoundId(),
                        Map.of("executionId", executionId, "message", text));
            }
        });
    }

    @Override
    @Transactional
    public int interruptOrphanExecutions() {
        List<SimulationExecution> running = executions.findByStatus(SimulationStatus.RUNNING);
        for (SimulationExecution execution : running) {
            log.warn("Simulation {} was running when the application stopped; marking as INTERRUPTED",
                    execution.getId());
            execution.interrupt("Application restarted during the simulation");
            executions.save(execution);
            executions.saveError(execution.getId(), execution.getRoundId(),
                    "Application restarted during the simulation (minute " + execution.getCurrentMinute() + ")",
                    clock.now());
        }
        return running.size();
    }
}
