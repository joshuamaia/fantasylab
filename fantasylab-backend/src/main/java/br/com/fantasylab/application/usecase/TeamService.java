package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.TeamUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import br.com.fantasylab.domain.service.PatrimonyCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TeamService implements TeamUseCase {

    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final PlayerRepositoryPort players;
    private final UserRepositoryPort users;
    private final TeamContext context;
    private final PatrimonyCalculator patrimony;

    public TeamService(FantasyTeamRepositoryPort teams, LineupRepositoryPort lineups, PlayerRepositoryPort players,
                       UserRepositoryPort users, TeamContext context, PatrimonyCalculator patrimony) {
        this.teams = teams;
        this.lineups = lineups;
        this.players = players;
        this.users = users;
        this.context = context;
        this.patrimony = patrimony;
    }

    @Override
    public Views.TeamView myTeam(Long userId) {
        return view(context.team(userId), prices(), owners());
    }

    @Override
    @Transactional
    public Views.TeamView rename(Long userId, String name) {
        FantasyTeam team = context.team(userId);
        team.rename(name.trim());
        return view(teams.save(team), prices(), owners());
    }

    @Override
    public List<Views.TeamView> all() {
        Map<Long, BigDecimal> prices = prices();
        Map<Long, String> owners = owners();
        return teams.findAll().stream().map(t -> view(t, prices, owners)).toList();
    }

    private Views.TeamView view(FantasyTeam team, Map<Long, BigDecimal> prices, Map<Long, String> owners) {
        List<BigDecimal> lineupPrices = lineups.findByTeamId(team.getId()).map(Lineup::playerIds).orElse(List.of())
                .stream().map(prices::get).toList();
        return new Views.TeamView(team.getId(), team.getName(), owners.get(team.getUserId()), team.getBalance(),
                team.getTotalPoints(), team.getLastRoundPoints(), patrimony.patrimony(team.getBalance(), lineupPrices));
    }

    private Map<Long, BigDecimal> prices() {
        return players.findAll().stream().collect(Collectors.toMap(Player::getId, Player::getPrice));
    }

    private Map<Long, String> owners() {
        return users.findAll().stream().collect(Collectors.toMap(User::id, User::displayName, (a, b) -> a));
    }

}
