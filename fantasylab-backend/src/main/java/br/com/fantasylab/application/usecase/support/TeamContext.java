package br.com.fantasylab.application.usecase.support;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.port.out.ChampionshipRepositoryPort;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import org.springframework.stereotype.Component;

/** Loads the aggregates of the authenticated participant. */
@Component
public class TeamContext {

    private final FantasyTeamRepositoryPort teams;
    private final LineupRepositoryPort lineups;
    private final ChampionshipRepositoryPort championships;

    public TeamContext(FantasyTeamRepositoryPort teams, LineupRepositoryPort lineups,
                       ChampionshipRepositoryPort championships) {
        this.teams = teams;
        this.lineups = lineups;
        this.championships = championships;
    }

    public FantasyTeam team(Long userId) {
        return teams.findByUserId(userId).orElseThrow(() ->
                new BusinessException(ErrorCode.TEAM_NOT_FOUND, "The user has no fantasy team"));
    }

    public Lineup lineup(FantasyTeam team) {
        return lineups.findByTeamId(team.getId()).orElseGet(() -> Lineup.empty(team.getId(), Formation.F_4_3_3));
    }

    public Championship championship() {
        return championships.findCurrent().orElseThrow(() ->
                new BusinessException(ErrorCode.NOT_FOUND, "No championship available"));
    }

    /** Locks the championship row: serializes market operations with the start of a simulation. */
    public Championship lockedChampionshipWithOpenMarket() {
        Championship championship = championships.findCurrentForUpdate().orElseThrow(() ->
                new BusinessException(ErrorCode.NOT_FOUND, "No championship available"));
        requireMarketOpen(championship);
        return championship;
    }

    public void requireMarketOpen(Championship championship) {
        if (!championship.isMarketOpen()) {
            throw new BusinessException(ErrorCode.MARKET_CLOSED, "The market is closed");
        }
    }
}
