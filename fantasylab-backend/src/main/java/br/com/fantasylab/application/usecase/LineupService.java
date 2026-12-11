package br.com.fantasylab.application.usecase;

import br.com.fantasylab.application.usecase.support.LineupViewBuilder;
import br.com.fantasylab.application.usecase.support.TeamContext;
import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.port.in.LineupUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/** Lineup management. Every change requires the market to be open. */
@Service
@Transactional
public class LineupService implements LineupUseCase {

    private final LineupRepositoryPort lineups;
    private final TeamContext context;
    private final LineupViewBuilder views;

    public LineupService(LineupRepositoryPort lineups, TeamContext context, LineupViewBuilder views) {
        this.lineups = lineups;
        this.context = context;
        this.views = views;
    }

    @Override
    @Transactional(readOnly = true)
    public Views.LineupView current(Long userId) {
        FantasyTeam team = context.team(userId);
        return views.build(team, context.lineup(team), context.championship());
    }

    @Override
    public Views.LineupView changeFormation(Long userId, Formation formation) {
        return modify(userId, lineup -> lineup.changeFormation(formation));
    }

    @Override
    public Views.LineupView chooseCaptain(Long userId, Long playerId) {
        return modify(userId, lineup -> lineup.chooseCaptain(playerId));
    }

    @Override
    public Views.LineupView confirm(Long userId) {
        return modify(userId, Lineup::confirm);
    }

    @Override
    public Views.LineupView saveDraft(Long userId) {
        return modify(userId, Lineup::saveAsDraft);
    }

    @Override
    public List<Views.FormationView> formations() {
        return Arrays.stream(Formation.values())
                .map(f -> new Views.FormationView(f.name(), f.label(), f.slots())).toList();
    }

    private Views.LineupView modify(Long userId, Consumer<Lineup> change) {
        Championship championship = context.lockedChampionshipWithOpenMarket();
        FantasyTeam team = context.team(userId);
        Lineup lineup = context.lineup(team);
        change.accept(lineup);
        return views.build(team, lineups.save(lineup), championship);
    }
}
