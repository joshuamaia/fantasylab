package br.com.fantasylab.application.usecase.support;

import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.PageResult;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerAttributes;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Converts domain models into output views. */
@Component
public class ViewAssembler {

    private final ClubRepositoryPort clubs;

    public ViewAssembler(ClubRepositoryPort clubs) {
        this.clubs = clubs;
    }

    public Map<Long, Views.ClubView> clubViews() {
        return clubs.findAll().stream().map(this::club)
                .collect(Collectors.toMap(Views.ClubView::id, Function.identity()));
    }

    public Views.ClubView club(Club c) {
        return new Views.ClubView(c.id(), c.name(), c.shortName(), c.city(), c.primaryColor(), c.secondaryColor(),
                c.crestPattern());
    }

    public Views.PlayerView player(Player p, Map<Long, Views.ClubView> clubViews, Set<Long> myPlayerIds) {
        return new Views.PlayerView(p.getId(), p.getName(), clubViews.get(p.getClubId()), p.getPosition(), p.getAge(),
                p.getShirtNumber(), p.getPrice(), p.getPreviousPrice(), p.priceVariation(), p.getAverageScore(),
                p.getLastScore(), p.getTotalScore(), p.getGamesPlayed(), p.getStatus(), p.getAvatarSeed(),
                myPlayerIds != null && myPlayerIds.contains(p.getId()));
    }

    public Views.AttributesView attributes(Player p) {
        PlayerAttributes a = p.getAttributes();
        return new Views.AttributesView(a.attack(), a.defense(), a.creativity(), a.discipline(), a.finishing(),
                a.goalkeeping(), a.involvement(), p.overall());
    }

    public Views.MatchView match(Match m, int roundNumber, Map<Long, Views.ClubView> clubViews) {
        return new Views.MatchView(m.getId(), roundNumber, clubViews.get(m.getHomeClubId()),
                clubViews.get(m.getAwayClubId()), m.getHomeScore(), m.getAwayScore(), m.getStatus(),
                m.getCurrentMinute());
    }

    public Views.EventView event(MatchEvent e, int roundNumber, Map<Long, Player> players,
                                 Map<Long, Views.ClubView> clubViews) {
        Player player = players.get(e.playerId());
        Player related = e.relatedPlayerId() == null ? null : players.get(e.relatedPlayerId());
        Views.ClubView club = clubViews.get(e.clubId());
        return new Views.EventView(e.id(), e.matchId(), e.sequence(), e.minute(), e.type(), e.playerId(),
                player == null ? null : player.getName(), e.clubId(), club == null ? null : club.shortName(),
                e.relatedPlayerId(), related == null ? null : related.getName(), roundNumber);
    }

    public <T, R> Views.PageView<R> page(PageResult<T> page, Function<T, R> mapper) {
        PageResult<R> mapped = page.map(mapper);
        return new Views.PageView<>(mapped.content(), mapped.page(), mapped.size(), mapped.totalElements(),
                mapped.totalPages());
    }

    public static Map<Long, Player> byId(Collection<Player> players) {
        return players.stream().collect(Collectors.toMap(Player::getId, Function.identity()));
    }
}
