package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.RankingSnapshot;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.TeamScore;
import br.com.fantasylab.domain.port.in.HistoryQueryUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupSnapshotRepositoryPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.PriceHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.RankingHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Historical queries. They read only snapshots and per-round records, so later changes to
 * the current lineup or to the scoring rules never alter the history.
 */
@Service
@Transactional(readOnly = true)
public class HistoryService implements HistoryQueryUseCase {

    private final TeamContext context;
    private final LineupSnapshotRepositoryPort snapshots;
    private final ScoreRepositoryPort scores;
    private final RankingHistoryRepositoryPort rankingHistory;
    private final ChampionshipRepositoryPort championships;
    private final MatchRepositoryPort matches;
    private final PlayerRepositoryPort players;
    private final PriceHistoryRepositoryPort priceHistory;
    private final ViewAssembler assembler;

    public HistoryService(TeamContext context, LineupSnapshotRepositoryPort snapshots, ScoreRepositoryPort scores,
                          RankingHistoryRepositoryPort rankingHistory, ChampionshipRepositoryPort championships,
                          MatchRepositoryPort matches, PlayerRepositoryPort players,
                          PriceHistoryRepositoryPort priceHistory, ViewAssembler assembler) {
        this.context = context;
        this.snapshots = snapshots;
        this.scores = scores;
        this.rankingHistory = rankingHistory;
        this.championships = championships;
        this.matches = matches;
        this.players = players;
        this.priceHistory = priceHistory;
        this.assembler = assembler;
    }

    @Override
    public List<Views.LineupHistoryView> lineups(Long userId) {
        FantasyTeam team = context.team(userId);
        Map<Long, Integer> numbers = roundNumbers();
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        Map<Long, Player> playerById = ViewAssembler.byId(players.findAll());
        Map<Long, Integer> positions = rankingHistory.findByTeam(team.getId()).stream()
                .collect(Collectors.toMap(RankingSnapshot::roundId, RankingSnapshot::position));
        return snapshots.findByTeam(team.getId()).stream()
                .sorted(Comparator.comparing((LineupSnapshot s) -> numbers.getOrDefault(s.roundId(), 0)).reversed())
                .map(s -> {
                    Map<Long, BigDecimal> points = scores.findPlayerScoresByRound(s.roundId()).stream()
                            .collect(Collectors.toMap(PlayerScore::playerId, PlayerScore::points));
                    BigDecimal teamPoints = scores.findTeamScoresByRound(s.roundId()).stream()
                            .filter(ts -> ts.teamId().equals(team.getId())).map(TeamScore::points)
                            .findFirst().orElse(Money.ZERO);
                    List<Views.SnapshotPlayerView> list = s.players().stream()
                            .map(sp -> new Views.SnapshotPlayerView(sp.playerId(), sp.playerName(),
                                    clubs.get(sp.clubId()), sp.position(), sp.price(),
                                    points.getOrDefault(sp.playerId(), Money.ZERO),
                                    sp.playerId().equals(s.captainId()),
                                    playerById.containsKey(sp.playerId())
                                            ? playerById.get(sp.playerId()).getAvatarSeed() : 0))
                            .sorted(Comparator.comparing(Views.SnapshotPlayerView::position)
                                    .thenComparing(Views.SnapshotPlayerView::playerId))
                            .toList();
                    return new Views.LineupHistoryView(numbers.getOrDefault(s.roundId(), 0), s.formation().label(),
                            s.captainId(), s.teamValue(), teamPoints, positions.get(s.roundId()), list);
                }).toList();
    }

    @Override
    public List<Views.TeamRoundHistoryView> teamRounds(Long userId) {
        FantasyTeam team = context.team(userId);
        return rankingHistory.findByTeam(team.getId()).stream()
                .sorted(Comparator.comparingInt(RankingSnapshot::roundNumber))
                .map(h -> new Views.TeamRoundHistoryView(h.roundNumber(), h.roundPoints(), h.totalPoints(),
                        h.position(), h.patrimony())).toList();
    }

    @Override
    public List<Views.PlayerRoundScoreLine> playerScores(int roundNumber) {
        Round round = round(roundNumber);
        Map<Long, Player> byId = ViewAssembler.byId(players.findAll());
        return scores.findPlayerScoresByRound(round.getId()).stream()
                .filter(PlayerScore::played)
                .sorted(Comparator.comparing(PlayerScore::points).reversed())
                .map(s -> new Views.PlayerRoundScoreLine(s.playerId(), byId.get(s.playerId()).getName(), s.clubId(),
                        byId.get(s.playerId()).getPosition(), s.points(), s.minutesPlayed(), s.goals(), s.assists()))
                .toList();
    }

    @Override
    public Views.PageView<Views.EventView> events(Integer roundNumber, Long matchId, int page, int size) {
        Long roundId = roundNumber == null ? null : round(roundNumber).getId();
        Map<Long, Integer> numbers = roundNumbers();
        Map<Long, Player> byId = ViewAssembler.byId(players.findAll());
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        return assembler.page(matches.findEvents(roundId, matchId, null, page, size),
                e -> assembler.event(e, numbers.getOrDefault(e.roundId(), 0), byId, clubs));
    }

    @Override
    public List<Views.PricePointView> prices(Long playerId) {
        players.findById(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));
        Map<Long, Integer> numbers = roundNumbers();
        return priceHistory.findByPlayer(playerId).stream()
                .map(c -> new Views.PricePointView(numbers.getOrDefault(c.roundId(), 0), c.oldPrice(), c.newPrice(),
                        c.variation(), c.roundPoints()))
                .sorted(Comparator.comparingInt(Views.PricePointView::roundNumber)).toList();
    }

    @Override
    public List<Views.MatchView> results() {
        Map<Long, Integer> numbers = roundNumbers();
        Map<Long, Views.ClubView> clubs = assembler.clubViews();
        return matches.findAll().stream().filter(m -> m.getStatus() == MatchStatus.FINISHED)
                .sorted(Comparator.comparing((Match m) -> numbers.getOrDefault(m.getRoundId(), 0)).reversed()
                        .thenComparing(Match::getId))
                .map(m -> assembler.match(m, numbers.getOrDefault(m.getRoundId(), 0), clubs)).toList();
    }

    private Round round(int number) {
        Championship c = context.championship();
        return championships.findRound(c.getId(), number).orElseThrow(() -> new NotFoundException("Round", number));
    }

    private Map<Long, Integer> roundNumbers() {
        return championships.findRounds(context.championship().getId()).stream()
                .collect(Collectors.toMap(Round::getId, Round::getNumber));
    }
}
