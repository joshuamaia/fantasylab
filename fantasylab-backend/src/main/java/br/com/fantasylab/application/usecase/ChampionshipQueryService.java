package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.StandingRow;
import br.com.fantasylab.domain.port.in.ChampionshipQueryUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.PriceHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoreRepositoryPort;
import br.com.fantasylab.domain.service.StandingsCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ChampionshipQueryService implements ChampionshipQueryUseCase {

    private final ChampionshipRepositoryPort championships;
    private final MatchRepositoryPort matches;
    private final ClubRepositoryPort clubs;
    private final PlayerRepositoryPort players;
    private final ScoreRepositoryPort scores;
    private final PriceHistoryRepositoryPort priceHistory;
    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final ViewAssembler assembler;
    private final StandingsCalculator standingsCalculator;

    public ChampionshipQueryService(ChampionshipRepositoryPort championships, MatchRepositoryPort matches,
                                    ClubRepositoryPort clubs, PlayerRepositoryPort players, ScoreRepositoryPort scores,
                                    PriceHistoryRepositoryPort priceHistory, FantasyTeamRepositoryPort teams,
                                    LineupRepositoryPort lineups, ViewAssembler assembler,
                                    StandingsCalculator standingsCalculator) {
        this.championships = championships;
        this.matches = matches;
        this.clubs = clubs;
        this.players = players;
        this.scores = scores;
        this.priceHistory = priceHistory;
        this.teams = teams;
        this.lineups = lineups;
        this.assembler = assembler;
        this.standingsCalculator = standingsCalculator;
    }

    @Override
    public Views.ChampionshipView current() {
        Championship c = championship();
        List<Round> rounds = championships.findRounds(c.getId());
        RoundStatus status = rounds.stream().filter(r -> r.getNumber() == c.getCurrentRound())
                .map(Round::getStatus).findFirst().orElse(RoundStatus.FINISHED);
        int finished = (int) rounds.stream().filter(r -> r.getStatus() == RoundStatus.FINISHED).count();
        return new Views.ChampionshipView(c.getId(), c.getName(), c.getSeason(), c.getTotalRounds(),
                c.getCurrentRound(), c.isMarketOpen(), status, finished);
    }

    @Override
    public List<Views.StandingView> standings() {
        Map<Long, Views.ClubView> clubViews = assembler.clubViews();
        Map<Long, Integer> roundNumbers = roundNumbers();
        List<Match> all = matches.findAll();
        List<StandingRow> rows = standingsCalculator.calculate(clubViews.keySet(), all);
        List<Match> finished = all.stream().filter(m -> m.getStatus() == MatchStatus.FINISHED)
                .sorted(Comparator.comparing((Match m) -> roundNumbers.getOrDefault(m.getRoundId(), 0)).reversed())
                .toList();
        return rows.stream().map(r -> new Views.StandingView(r.position(), clubViews.get(r.clubId()), r.played(),
                r.wins(), r.draws(), r.losses(), r.goalsFor(), r.goalsAgainst(), r.goalDifference(), r.points(),
                form(r.clubId(), finished))).toList();
    }

    private List<String> form(Long clubId, List<Match> finishedDesc) {
        List<String> form = new ArrayList<>();
        for (Match m : finishedDesc) {
            if (form.size() == 5) {
                break;
            }
            if (!m.involves(clubId)) {
                continue;
            }
            int own = m.getHomeClubId().equals(clubId) ? m.getHomeScore() : m.getAwayScore();
            int other = m.getHomeClubId().equals(clubId) ? m.getAwayScore() : m.getHomeScore();
            form.add(own > other ? "W" : own == other ? "D" : "L");
        }
        return form;
    }

    @Override
    public List<Views.RoundView> rounds() {
        Championship c = championship();
        Map<Long, Views.ClubView> clubViews = assembler.clubViews();
        Map<Long, List<Match>> byRound = matches.findAll().stream().collect(Collectors.groupingBy(Match::getRoundId));
        return championships.findRounds(c.getId()).stream()
                .sorted(Comparator.comparingInt(Round::getNumber))
                .map(r -> roundView(r, byRound.getOrDefault(r.getId(), List.of()), clubViews)).toList();
    }

    @Override
    public Views.RoundView round(int number) {
        Championship c = championship();
        Round round = championships.findRound(c.getId(), number).orElseThrow(() -> new NotFoundException("Round", number));
        return roundView(round, matches.findByRound(round.getId()), assembler.clubViews());
    }

    private Views.RoundView roundView(Round r, List<Match> roundMatches, Map<Long, Views.ClubView> clubViews) {
        return new Views.RoundView(r.getId(), r.getNumber(), r.getStatus(), r.getStartedAt(), r.getFinishedAt(),
                roundMatches.stream().sorted(Comparator.comparing(Match::getId))
                        .map(m -> assembler.match(m, r.getNumber(), clubViews)).toList());
    }

    @Override
    public Views.MatchDetailView match(Long matchId) {
        Match match = matches.findById(matchId).orElseThrow(() -> new NotFoundException("Match", matchId));
        int roundNumber = roundNumbers().getOrDefault(match.getRoundId(), 0);
        Map<Long, Views.ClubView> clubViews = assembler.clubViews();
        List<Player> involved = new ArrayList<>(players.findByClubId(match.getHomeClubId()));
        involved.addAll(players.findByClubId(match.getAwayClubId()));
        Map<Long, Player> byId = ViewAssembler.byId(involved);
        List<Views.EventView> events = matches.findEventsByMatch(matchId).stream()
                .sorted(Comparator.comparingInt(br.com.fantasylab.domain.model.MatchEvent::sequence))
                .map(e -> assembler.event(e, roundNumber, byId, clubViews)).toList();
        List<Views.PlayerRoundScoreLine> lines = scores.findPlayerScoresByRound(match.getRoundId()).stream()
                .filter(s -> matchId.equals(s.matchId()))
                .sorted(Comparator.comparing(PlayerScore::points).reversed())
                .map(s -> {
                    Player p = byId.get(s.playerId());
                    return new Views.PlayerRoundScoreLine(s.playerId(), p == null ? null : p.getName(), s.clubId(),
                            p == null ? null : p.getPosition(), s.points(), s.minutesPlayed(), s.goals(), s.assists());
                }).toList();
        return new Views.MatchDetailView(assembler.match(match, roundNumber, clubViews), events, lines);
    }

    @Override
    public List<Views.MatchView> matches(Integer roundNumber, Long clubId) {
        Map<Long, Integer> numbers = roundNumbers();
        Map<Long, Views.ClubView> clubViews = assembler.clubViews();
        return matches.findAll().stream()
                .filter(m -> roundNumber == null || roundNumber.equals(numbers.get(m.getRoundId())))
                .filter(m -> clubId == null || m.involves(clubId))
                .sorted(Comparator.comparing((Match m) -> numbers.getOrDefault(m.getRoundId(), 0))
                        .thenComparing(Match::getId))
                .map(m -> assembler.match(m, numbers.getOrDefault(m.getRoundId(), 0), clubViews)).toList();
    }

    @Override
    public List<Views.ClubView> clubs() {
        return clubs.findAll().stream().sorted(Comparator.comparing(Club::name)).map(assembler::club).toList();
    }

    @Override
    public Views.ClubView club(Long clubId) {
        return assembler.club(clubs.findById(clubId).orElseThrow(() -> new NotFoundException("Club", clubId)));
    }

    @Override
    public List<Views.PlayerView> clubPlayers(Long clubId, Long userId) {
        Map<Long, Views.ClubView> clubViews = assembler.clubViews();
        Set<Long> mine = myPlayers(userId);
        return players.findByClubId(clubId).stream()
                .sorted(Comparator.comparing(Player::getPosition).thenComparing(Player::getShirtNumber))
                .map(p -> assembler.player(p, clubViews, mine)).toList();
    }

    @Override
    public Views.PlayerDetailView player(Long playerId, Long userId) {
        Player player = players.findById(playerId).orElseThrow(() -> new NotFoundException("Player", playerId));
        Map<Long, Integer> numbers = roundNumbers();
        List<Views.PricePointView> prices = priceHistory.findByPlayer(playerId).stream()
                .map(c -> new Views.PricePointView(numbers.getOrDefault(c.roundId(), 0), c.oldPrice(), c.newPrice(),
                        c.variation(), c.roundPoints()))
                .sorted(Comparator.comparingInt(Views.PricePointView::roundNumber)).toList();
        List<Views.PlayerRoundScoreView> roundScores = scores.findPlayerScoresByPlayer(playerId).stream()
                .map(s -> new Views.PlayerRoundScoreView(numbers.getOrDefault(s.roundId(), 0), s.matchId(), s.points(),
                        s.minutesPlayed(), s.goals(), s.assists(), s.saves(), s.yellowCards(), s.redCards()))
                .sorted(Comparator.comparingInt(Views.PlayerRoundScoreView::roundNumber)).toList();
        return new Views.PlayerDetailView(assembler.player(player, assembler.clubViews(), myPlayers(userId)),
                assembler.attributes(player), prices, roundScores);
    }

    private Set<Long> myPlayers(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return teams.findByUserId(userId).flatMap(t -> lineups.findByTeamId(t.getId()))
                .map(Lineup::playerIds).map(HashSet::new).map(s -> (Set<Long>) s).orElse(Set.of());
    }

    private Map<Long, Integer> roundNumbers() {
        return championships.findRounds(championship().getId()).stream()
                .collect(Collectors.toMap(Round::getId, Round::getNumber));
    }

    private Championship championship() {
        return championships.findCurrent().orElseThrow(() -> new NotFoundException("Championship", "current"));
    }

}
