package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.LineupViewBuilder;
import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.application.usecase.support.ViewAssembler;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.RankingSnapshot;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.DashboardUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.MatchRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.RankingHistoryRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DashboardService implements DashboardUseCase {

    private final TeamContext context;
    private final LineupViewBuilder lineupViews;
    private final RankingService rankingService;
    private final RankingHistoryRepositoryPort rankingHistory;
    private final PlayerRepositoryPort players;
    private final ChampionshipRepositoryPort championships;
    private final MatchRepositoryPort matches;
    private final UserRepositoryPort users;
    private final ViewAssembler assembler;

    public DashboardService(TeamContext context, LineupViewBuilder lineupViews, RankingService rankingService,
                            RankingHistoryRepositoryPort rankingHistory, PlayerRepositoryPort players,
                            ChampionshipRepositoryPort championships, MatchRepositoryPort matches,
                            UserRepositoryPort users, ViewAssembler assembler) {
        this.context = context;
        this.lineupViews = lineupViews;
        this.rankingService = rankingService;
        this.rankingHistory = rankingHistory;
        this.players = players;
        this.championships = championships;
        this.matches = matches;
        this.users = users;
        this.assembler = assembler;
    }

    @Override
    public Views.DashboardView dashboard(Long userId) {
        FantasyTeam team = context.team(userId);
        Championship championship = context.championship();
        Views.LineupView lineup = lineupViews.build(team, context.lineup(team), championship);
        Set<Long> mine = new HashSet<>(lineup.players().stream().map(p -> p.player().id()).toList());
        Map<Long, Views.ClubView> clubs = assembler.clubViews();

        Views.RankingView ranking = rankingService.general(userId);
        Integer position = ranking.rows().stream().filter(Views.RankingRowView::me)
                .map(Views.RankingRowView::position).findFirst().orElse(null);

        List<RankingSnapshot> history = rankingHistory.findByTeam(team.getId()).stream()
                .sorted(Comparator.comparingInt(RankingSnapshot::roundNumber)).toList();
        List<Views.ChartPointView> patrimony = new ArrayList<>(history.stream()
                .map(h -> new Views.ChartPointView(h.roundNumber(), h.patrimony())).toList());
        List<Views.ChartPointView> scoresChart = history.stream()
                .map(h -> new Views.ChartPointView(h.roundNumber(), h.roundPoints())).toList();

        Optional<Round> current = championships.findRound(championship.getId(), championship.getCurrentRound());
        RoundStatus status = current.map(Round::getStatus).orElse(RoundStatus.FINISHED);
        if (status != RoundStatus.FINISHED && patrimony.stream()
                .noneMatch(p -> p.roundNumber() == championship.getCurrentRound())) {
            patrimony.add(new Views.ChartPointView(championship.getCurrentRound(), lineup.patrimony()));
        }
        List<Views.MatchView> nextMatches = current.map(r -> matches.findByRound(r.getId()).stream()
                .map(m -> assembler.match(m, r.getNumber(), clubs)).toList()).orElse(List.of());

        String owner = users.findById(team.getUserId()).map(User::displayName).orElse(null);
        return new Views.DashboardView(team.getId(), team.getName(), owner, lineup.patrimony(), team.getBalance(),
                team.getLastRoundPoints(), team.getTotalPoints(), position, ranking.rows().size(),
                championship.isMarketOpen(), championship.getCurrentRound(), status, championship.getTotalRounds(),
                players.topValued(5).stream().map(p -> assembler.player(p, clubs, mine)).toList(),
                players.topScorers(5).stream().map(p -> assembler.player(p, clubs, mine)).toList(),
                patrimony, scoresChart, lineup, nextMatches);
    }
}
