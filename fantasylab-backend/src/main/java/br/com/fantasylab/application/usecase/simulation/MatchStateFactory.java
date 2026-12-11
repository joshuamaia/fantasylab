package br.com.fantasylab.application.usecase.simulation;

import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.service.MatchState;
import br.com.fantasylab.domain.service.SeededRandom;
import br.com.fantasylab.domain.service.SimEvent;
import br.com.fantasylab.domain.service.Squad;
import br.com.fantasylab.domain.service.SquadSelector;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Rebuilds the state of a match from the deterministic squads and the persisted events.
 * This is what makes ticks idempotent and simulations resumable.
 */
@Component
public class MatchStateFactory {

    private final SquadSelector squadSelector;

    public MatchStateFactory(SquadSelector squadSelector) {
        this.squadSelector = squadSelector;
    }

    public MatchState rebuild(long seed, int roundNumber, Match match, Map<Long, List<Player>> playersByClub,
                              List<MatchEvent> persistedEvents) {
        Squad home = squad(seed, roundNumber, match.getHomeClubId(), playersByClub);
        Squad away = squad(seed, roundNumber, match.getAwayClubId(), playersByClub);
        MatchState state = new MatchState(match.getId(), home, away);
        persistedEvents.stream().sorted(Comparator.comparingInt(MatchEvent::sequence))
                .forEach(e -> state.apply(new SimEvent(e.sequence(), e.minute(), e.type(), e.playerId(), e.clubId(),
                        e.relatedPlayerId())));
        state.advanceTo(match.getCurrentMinute());
        return state;
    }

    private Squad squad(long seed, int roundNumber, Long clubId, Map<Long, List<Player>> playersByClub) {
        return squadSelector.select(clubId, playersByClub.getOrDefault(clubId, List.of()),
                SeededRandom.of(seed, roundNumber, clubId, 17));
    }
}
