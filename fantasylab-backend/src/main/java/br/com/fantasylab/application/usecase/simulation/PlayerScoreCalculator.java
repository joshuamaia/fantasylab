package br.com.fantasylab.application.usecase.simulation;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.PlayerScore;
import br.com.fantasylab.domain.model.ScoringRules;
import br.com.fantasylab.domain.service.MatchState;
import br.com.fantasylab.domain.service.ScoringEngine;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Recomputes the round score of every participating player from all persisted events. */
@Component
public class PlayerScoreCalculator {

    private final ScoringEngine scoringEngine;

    public PlayerScoreCalculator(ScoringEngine scoringEngine) {
        this.scoringEngine = scoringEngine;
    }

    public List<PlayerScore> compute(Long roundId, Collection<MatchState> states,
                                     Map<Long, List<MatchEvent>> eventsByPlayer, ScoringRules rules) {
        List<PlayerScore> result = new ArrayList<>();
        for (MatchState state : states) {
            for (MatchState.Participation p : state.participations()) {
                Long playerId = p.player().getId();
                List<EventType> types = eventsByPlayer.getOrDefault(playerId, List.of()).stream()
                        .filter(e -> e.matchId().equals(state.matchId()))
                        .map(MatchEvent::type).toList();
                result.add(new PlayerScore(roundId, playerId, state.matchId(), p.clubId(),
                        scoringEngine.playerPoints(types, rules), p.minutesPlayed(state.minute()),
                        count(types, EventType.GOAL), count(types, EventType.ASSIST),
                        count(types, EventType.GOALKEEPER_SAVE) + count(types, EventType.PENALTY_SAVE),
                        count(types, EventType.YELLOW_CARD), count(types, EventType.RED_CARD)));
            }
        }
        return result;
    }

    private int count(List<EventType> types, EventType type) {
        return (int) types.stream().filter(t -> t == type).count();
    }
}
