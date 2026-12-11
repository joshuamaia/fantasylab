package br.com.fantasylab.application.usecase.support;

import br.com.fantasylab.domain.enums.LineupStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.LineupPlayer;
import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupSnapshotRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.service.PatrimonyCalculator;
import br.com.fantasylab.domain.service.ScoringEngine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds the lineup view: players, finances, validation issues and live points. */
@Component
public class LineupViewBuilder {

    private final PlayerRepositoryPort players;
    private final ChampionshipRepositoryPort championships;
    private final ScoreRepositoryPort scores;
    private final LineupSnapshotRepositoryPort snapshots;
    private final ViewAssembler assembler;
    private final PatrimonyCalculator patrimonyCalculator;
    private final ScoringEngine scoringEngine;

    public LineupViewBuilder(PlayerRepositoryPort players, ChampionshipRepositoryPort championships,
                             ScoreRepositoryPort scores, LineupSnapshotRepositoryPort snapshots,
                             ViewAssembler assembler, PatrimonyCalculator patrimonyCalculator,
                             ScoringEngine scoringEngine) {
        this.players = players;
        this.championships = championships;
        this.scores = scores;
        this.snapshots = snapshots;
        this.assembler = assembler;
        this.patrimonyCalculator = patrimonyCalculator;
        this.scoringEngine = scoringEngine;
    }

    public Views.LineupView build(FantasyTeam team, Lineup lineup, Championship championship) {
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        Map<Long, Player> lineupPlayers = players.findByIds(lineup.playerIds()).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        Optional<Round> round = championships.findRound(championship.getId(), championship.getCurrentRound());
        RoundStatus roundStatus = round.map(Round::getStatus).orElse(RoundStatus.FINISHED);

        Map<Long, BigDecimal> livePoints = Map.of();
        BigDecimal liveRoundPoints = null;
        if (round.isPresent() && roundStatus == RoundStatus.IN_PROGRESS) {
            livePoints = scores.findPlayerScoresByRound(round.get().getId()).stream()
                    .collect(Collectors.toMap(PlayerScore::playerId, PlayerScore::points));
            Optional<LineupSnapshot> snapshot = snapshots.findByRoundAndTeam(round.get().getId(), team.getId());
            if (snapshot.isPresent()) {
                liveRoundPoints = scoringEngine.teamPoints(snapshot.get().playerIds(), snapshot.get().captainId(),
                        livePoints);
            }
        }

        HashSet<Long> mine = new HashSet<>(lineup.playerIds());
        List<Views.LineupPlayerView> playerViews = new ArrayList<>();
        for (LineupPlayer lp : lineup.getPlayers()) {
            Player p = lineupPlayers.get(lp.playerId());
            if (p == null) {
                continue;
            }
            BigDecimal points = roundStatus == RoundStatus.IN_PROGRESS
                    ? livePoints.getOrDefault(p.getId(), Money.ZERO) : p.getLastScore();
            playerViews.add(new Views.LineupPlayerView(assembler.player(p, clubs, mine), points,
                    p.getId().equals(lineup.getCaptainId())));
        }
        playerViews.sort(Comparator.comparing((Views.LineupPlayerView v) -> v.player().position())
                .thenComparing(v -> v.player().name()));

        BigDecimal teamValue = Money.scale(lineupPlayers.values().stream().map(Player::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal patrimony = patrimonyCalculator.patrimony(team.getBalance(),
                lineupPlayers.values().stream().map(Player::getPrice).toList());

        List<String> issues = new ArrayList<>();
        if (lineup.getPlayers().size() != 11) {
            issues.add("LINEUP_INCOMPLETE");
        }
        lineup.pendingAdjustments().forEach((position, diff) ->
                issues.add((diff > 0 ? "POSITION_EXCESS:" : "POSITION_MISSING:") + position + ":" + Math.abs(diff)));
        if (lineup.getCaptainId() == null) {
            issues.add("CAPTAIN_REQUIRED");
        }
        Map<Position, Integer> slots = lineup.getFormation().slots();
        return new Views.LineupView(team.getId(), team.getName(), lineup.getFormation().label(),
                lineup.getCaptainId(), lineup.getStatus() == null ? LineupStatus.DRAFT : lineup.getStatus(),
                team.getBalance(), teamValue, patrimony, championship.isMarketOpen(), championship.getCurrentRound(),
                roundStatus, playerViews, slots, lineup.pendingAdjustments(), issues.isEmpty(), issues,
                liveRoundPoints);
    }
}
