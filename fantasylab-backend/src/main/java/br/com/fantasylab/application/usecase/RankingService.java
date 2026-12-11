package br.com.fantasylab.application.usecase;

import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.RankingCandidate;
import br.com.fantasylab.domain.model.RankingEntry;
import br.com.fantasylab.domain.model.RankingSnapshot;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.RankingQueryUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.RankingHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import br.com.fantasylab.domain.service.PatrimonyCalculator;
import br.com.fantasylab.domain.service.RankingPolicy;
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
 * Participant rankings: general (accumulated points), round and patrimony. While a round is
 * in progress the general ranking is live: accumulated points + partial round points.
 */
@Service
@Transactional(readOnly = true)
public class RankingService implements RankingQueryUseCase {

    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final PlayerRepositoryPort players;
    private final UserRepositoryPort users;
    private final ChampionshipRepositoryPort championships;
    private final ScoreRepositoryPort scores;
    private final RankingHistoryRepositoryPort history;
    private final RankingPolicy policy;
    private final PatrimonyCalculator patrimonyCalculator;

    public RankingService(FantasyTeamRepositoryPort teams, LineupRepositoryPort lineups, PlayerRepositoryPort players,
                          UserRepositoryPort users, ChampionshipRepositoryPort championships,
                          ScoreRepositoryPort scores, RankingHistoryRepositoryPort history, RankingPolicy policy,
                          PatrimonyCalculator patrimonyCalculator) {
        this.teams = teams;
        this.lineups = lineups;
        this.players = players;
        this.users = users;
        this.championships = championships;
        this.scores = scores;
        this.history = history;
        this.policy = policy;
        this.patrimonyCalculator = patrimonyCalculator;
    }

    @Override
    public Views.RankingView general(Long userId) {
        Optional<Round> live = roundInProgress();
        Map<Long, BigDecimal> livePoints = live.map(r -> teamPoints(r.getId())).orElse(null);
        return generalRanking(livePoints, live.map(Round::getNumber).orElse(null), userId);
    }

    /** General ranking adding the partial points of the round in progress (if any). */
    public Views.RankingView generalRanking(Map<Long, BigDecimal> liveRoundPoints, Integer roundNumber, Long userId) {
        List<FantasyTeam> all = teams.findAll();
        Map<Long, BigDecimal> patrimony = patrimonies(all);
        List<RankingCandidate> candidates = all.stream().map(t -> {
            BigDecimal total = t.getTotalPoints();
            BigDecimal last = t.getLastRoundPoints();
            if (liveRoundPoints != null) {
                last = liveRoundPoints.getOrDefault(t.getId(), Money.ZERO);
                total = Money.scale(total.add(last));
            }
            return new RankingCandidate(t.getId(), total, last, patrimony.get(t.getId()));
        }).toList();
        List<RankingEntry> entries = policy.rank(candidates, RankingPolicy.GENERAL);
        Map<Long, Integer> previous = previousPositions(liveRoundPoints != null);
        return new Views.RankingView("GENERAL", roundNumber, liveRoundPoints != null,
                rows(entries, all, previous, userId));
    }

    @Override
    public Views.RankingView round(Integer roundNumber, Long userId) {
        Championship c = championships.findCurrent().orElseThrow();
        Optional<Round> round = roundNumber != null
                ? championships.findRound(c.getId(), roundNumber)
                : roundInProgress().or(() -> lastFinished(c));
        if (round.isEmpty()) {
            return new Views.RankingView("ROUND", roundNumber, false, List.of());
        }
        Map<Long, BigDecimal> points = teamPoints(round.get().getId());
        List<FantasyTeam> all = teams.findAll();
        Map<Long, BigDecimal> patrimony = patrimonies(all);
        List<RankingCandidate> candidates = all.stream().map(t -> new RankingCandidate(t.getId(), t.getTotalPoints(),
                points.getOrDefault(t.getId(), Money.ZERO), patrimony.get(t.getId()))).toList();
        List<RankingEntry> entries = policy.rank(candidates, RankingPolicy.ROUND);
        return new Views.RankingView("ROUND", round.get().getNumber(),
                round.get().getStatus() == RoundStatus.IN_PROGRESS, rows(entries, all, Map.of(), userId));
    }

    @Override
    public Views.RankingView patrimony(Long userId) {
        List<FantasyTeam> all = teams.findAll();
        Map<Long, BigDecimal> patrimony = patrimonies(all);
        List<RankingCandidate> candidates = all.stream().map(t -> new RankingCandidate(t.getId(), t.getTotalPoints(),
                t.getLastRoundPoints(), patrimony.get(t.getId()))).toList();
        return new Views.RankingView("PATRIMONY", null, false,
                rows(policy.rank(candidates, RankingPolicy.PATRIMONY), all, Map.of(), userId));
    }

    /** Final ranking of a finished round, persisted as history. */
    public List<RankingSnapshot> consolidate(Round round) {
        List<FantasyTeam> all = teams.findAll();
        Map<Long, BigDecimal> patrimony = patrimonies(all);
        Map<Long, BigDecimal> points = teamPoints(round.getId());
        List<RankingCandidate> candidates = all.stream().map(t -> new RankingCandidate(t.getId(), t.getTotalPoints(),
                t.getLastRoundPoints(), patrimony.get(t.getId()))).toList();
        return policy.general(candidates).stream().map(e -> new RankingSnapshot(round.getId(), round.getNumber(),
                e.teamId(), e.position(), points.getOrDefault(e.teamId(), Money.ZERO), e.totalPoints(),
                e.patrimony())).toList();
    }

    public Map<Long, BigDecimal> patrimonies(List<FantasyTeam> all) {
        Map<Long, BigDecimal> prices = players.findAll().stream()
                .collect(Collectors.toMap(Player::getId, Player::getPrice));
        Map<Long, List<Long>> lineupPlayers = lineups.findAll().stream()
                .collect(Collectors.toMap(Lineup::getTeamId, Lineup::playerIds));
        return all.stream().collect(Collectors.toMap(FantasyTeam::getId, t -> patrimonyCalculator.patrimony(
                t.getBalance(), lineupPlayers.getOrDefault(t.getId(), List.of()).stream().map(prices::get).toList())));
    }

    private Map<Long, BigDecimal> teamPoints(Long roundId) {
        return scores.findTeamScoresByRound(roundId).stream()
                .collect(Collectors.toMap(TeamScore::teamId, TeamScore::points));
    }

    /**
     * Baseline for the position variation: during a live round, the last consolidated ranking;
     * otherwise the ranking before the last finished round.
     */
    private Map<Long, Integer> previousPositions(boolean live) {
        Championship c = championships.findCurrent().orElse(null);
        if (c == null) {
            return Map.of();
        }
        List<Round> finished = championships.findRounds(c.getId()).stream()
                .filter(r -> r.getStatus() == RoundStatus.FINISHED)
                .sorted(Comparator.comparingInt(Round::getNumber).reversed()).toList();
        int index = live ? 0 : 1;
        if (finished.size() <= index) {
            return Map.of();
        }
        return history.findByRound(finished.get(index).getId()).stream()
                .collect(Collectors.toMap(RankingSnapshot::teamId, RankingSnapshot::position));
    }

    private Optional<Round> roundInProgress() {
        return championships.findCurrent().flatMap(c -> championships.findRound(c.getId(), c.getCurrentRound()))
                .filter(r -> r.getStatus() == RoundStatus.IN_PROGRESS);
    }

    private Optional<Round> lastFinished(Championship c) {
        return championships.findRounds(c.getId()).stream()
                .filter(r -> r.getStatus() == RoundStatus.FINISHED)
                .max(Comparator.comparingInt(Round::getNumber));
    }

    private List<Views.RankingRowView> rows(List<RankingEntry> entries, List<FantasyTeam> all,
                                           Map<Long, Integer> previous, Long userId) {
        Map<Long, FantasyTeam> byId = all.stream().collect(Collectors.toMap(FantasyTeam::getId, t -> t));
        Map<Long, String> owners = users.findAll().stream()
                .collect(Collectors.toMap(User::id, User::displayName, (a, b) -> a));
        List<Views.RankingRowView> rows = new ArrayList<>();
        for (RankingEntry e : entries) {
            FantasyTeam t = byId.get(e.teamId());
            Integer prev = previous.get(e.teamId());
            rows.add(new Views.RankingRowView(e.position(), t.getId(), t.getName(), owners.get(t.getUserId()),
                    e.lastRoundPoints(), e.totalPoints(), e.patrimony(), prev == null ? null : prev - e.position(),
                    userId != null && userId.equals(t.getUserId())));
        }
        return rows;
    }
}
