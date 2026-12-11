package br.com.fantasylab.application.usecase.simulation;

import br.com.fantasylab.application.usecase.RankingService;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.PriceChange;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LiveEventPublisherPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.PriceHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.RankingHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort;
import br.com.fantasylab.domain.service.PlayerStatusPolicy;
import br.com.fantasylab.domain.service.SeededRandom;
import br.com.fantasylab.domain.service.ValuationPolicy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Closes a round (always inside the caller's transaction, so it is all-or-nothing):
 * player valuation, availability, team totals, ranking history, next round and market.
 */
@Component
public class RoundFinalizer {

    private final ScoreRepositoryPort scores;
    private final PlayerRepositoryPort players;
    private final PriceHistoryRepositoryPort priceHistory;
    private final FantasyTeamRepositoryPort teams;
    private final RankingHistoryRepositoryPort rankingHistory;
    private final ChampionshipRepositoryPort championships;
    private final SimulationExecutionRepositoryPort executions;
    private final LiveEventPublisherPort publisher;
    private final ClockPort clock;
    private final ValuationPolicy valuationPolicy;
    private final PlayerStatusPolicy statusPolicy;
    private final RankingService rankingService;

    public RoundFinalizer(ScoreRepositoryPort scores, PlayerRepositoryPort players,
                          PriceHistoryRepositoryPort priceHistory, FantasyTeamRepositoryPort teams,
                          RankingHistoryRepositoryPort rankingHistory, ChampionshipRepositoryPort championships,
                          SimulationExecutionRepositoryPort executions, LiveEventPublisherPort publisher,
                          ClockPort clock, ValuationPolicy valuationPolicy, PlayerStatusPolicy statusPolicy,
                          RankingService rankingService) {
        this.scores = scores;
        this.players = players;
        this.priceHistory = priceHistory;
        this.teams = teams;
        this.rankingHistory = rankingHistory;
        this.championships = championships;
        this.executions = executions;
        this.publisher = publisher;
        this.clock = clock;
        this.valuationPolicy = valuationPolicy;
        this.statusPolicy = statusPolicy;
        this.rankingService = rankingService;
    }

    public void finalizeRound(SimulationExecution execution, Round round, Championship championship) {
        Map<Long, PlayerScore> roundScores = scores.findPlayerScoresByRound(round.getId()).stream()
                .collect(Collectors.toMap(PlayerScore::playerId, Function.identity()));
        List<Map<String, Object>> priceChanges = new ArrayList<>();

        if (!priceHistory.existsForRound(round.getId())) {
            List<Player> all = new ArrayList<>(players.findAll());
            all.sort(Comparator.comparing(Player::getId));
            SplittableRandom rng = SeededRandom.of(championship.getSeed(), round.getNumber(), 99);
            List<PriceChange> changes = new ArrayList<>();
            for (Player player : all) {
                PlayerScore score = roundScores.get(player.getId());
                if (score != null && score.played()) {
                    BigDecimal oldPrice = player.getPrice();
                    BigDecimal newPrice = valuationPolicy.newPrice(oldPrice, player.getAverageScore(), score.points());
                    changes.add(new PriceChange(player.getId(), round.getId(), oldPrice, newPrice,
                            Money.scale(newPrice.subtract(oldPrice)), score.points()));
                    player.applyRoundPerformance(score.points(), newPrice);
                    priceChanges.add(Map.of("playerId", player.getId(), "name", player.getName(),
                            "oldPrice", oldPrice, "newPrice", newPrice,
                            "variation", Money.scale(newPrice.subtract(oldPrice)), "points", score.points()));
                } else {
                    player.applyRoundAbsence();
                }
                statusPolicy.update(player, score, rng);
            }
            players.saveAll(all);
            priceHistory.saveAll(changes);
        }

        List<TeamScore> teamScores = scores.findTeamScoresByRound(round.getId());
        Map<Long, BigDecimal> pointsByTeam = new HashMap<>();
        teamScores.forEach(ts -> pointsByTeam.put(ts.teamId(), ts.points()));
        scores.upsertTeamScores(round.getId(), teamScores.stream()
                .map(ts -> new TeamScore(ts.roundId(), ts.teamId(), ts.points(), true)).toList());
        for (FantasyTeam team : teams.findAll()) {
            team.registerRoundPoints(pointsByTeam.getOrDefault(team.getId(), Money.ZERO));
            teams.save(team);
        }

        rankingHistory.saveAll(rankingService.consolidate(round));

        round.finish(clock.now());
        championships.saveRound(round);
        Integer nextRound = null;
        if (championship.hasNextRound()) {
            championship.advanceRound();
            championships.findRound(championship.getId(), championship.getCurrentRound()).ifPresent(next -> {
                next.open();
                championships.saveRound(next);
            });
            championship.openMarket();
            nextRound = championship.getCurrentRound();
        } else {
            championship.closeMarket();
        }
        championships.save(championship);
        execution.progress(SimulationExecution.FINAL_MINUTE, clock.now());
        execution.complete(clock.now());
        executions.save(execution);

        priceChanges.sort(Comparator.comparing((Map<String, Object> m) -> (BigDecimal) m.get("variation")).reversed());
        publisher.publish(LiveEventTypes.PLAYER_PRICE_UPDATED, round.getId(),
                Map.of("roundNumber", round.getNumber(), "changes", priceChanges));
        publisher.publish(LiveEventTypes.RANKING_UPDATED, round.getId(),
                rankingService.generalRanking(null, round.getNumber(), null));
        Map<String, Object> finished = new HashMap<>();
        finished.put("roundNumber", round.getNumber());
        finished.put("nextRound", nextRound);
        finished.put("marketOpen", championship.isMarketOpen());
        publisher.publish(LiveEventTypes.ROUND_FINISHED, round.getId(), finished);
    }
}
