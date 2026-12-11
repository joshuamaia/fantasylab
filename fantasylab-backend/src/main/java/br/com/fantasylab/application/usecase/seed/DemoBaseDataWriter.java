package br.com.fantasylab.application.usecase.seed;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.ScoringRules;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.domain.port.out.PasswordHasherPort;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.ScoringRuleRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import br.com.fantasylab.domain.service.ScheduleGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Writes clubs, players, users, teams, scoring rules and the championship in one transaction. */
@Component
public class DemoBaseDataWriter {

    private final ClubRepositoryPort clubs;
    private final PlayerRepositoryPort players;
    private final UserRepositoryPort users;
    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final ScoringRuleRepositoryPort scoringRules;
    private final ChampionshipRepositoryPort championships;
    private final PasswordHasherPort hasher;
    private final ScheduleGenerator scheduleGenerator;

    public DemoBaseDataWriter(ClubRepositoryPort clubs, PlayerRepositoryPort players, UserRepositoryPort users,
                              FantasyTeamRepositoryPort teams, LineupRepositoryPort lineups,
                              ScoringRuleRepositoryPort scoringRules, ChampionshipRepositoryPort championships,
                              PasswordHasherPort hasher, ScheduleGenerator scheduleGenerator) {
        this.clubs = clubs;
        this.players = players;
        this.users = users;
        this.teams = teams;
        this.lineups = lineups;
        this.scoringRules = scoringRules;
        this.championships = championships;
        this.hasher = hasher;
        this.scheduleGenerator = scheduleGenerator;
    }

    @Transactional
    public boolean writeIfEmpty(long seed) {
        if (clubs.count() > 0) {
            return false;
        }
        DemoDataFactory factory = new DemoDataFactory(seed);
        List<Club> savedClubs = clubs.saveAll(factory.clubs());
        List<Player> allPlayers = new ArrayList<>();
        for (int i = 0; i < savedClubs.size(); i++) {
            allPlayers.addAll(factory.players(savedClubs.get(i).id(), DemoDataFactory.CLUBS.get(i).tier()));
        }
        players.saveAll(allPlayers);

        for (DemoDataFactory.UserSeed seedUser : DemoDataFactory.USERS) {
            User user = users.save(new User(null, seedUser.username(), hasher.hash(seedUser.password()),
                    seedUser.displayName(), seedUser.role()));
            FantasyTeam team = teams.save(FantasyTeam.create(user.id(), seedUser.teamName()));
            lineups.save(Lineup.empty(team.getId(), Formation.F_4_3_3));
        }
        scoringRules.saveCurrent(ScoringRules.defaults());
        Championship championship = new Championship(null, "Liga FantasyLab", 2026, 38, 1, true, seed, null);
        championships.create(championship,
                scheduleGenerator.generate(savedClubs.stream().map(Club::id).toList(), seed));
        return true;
    }
}
