package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.MatchEvent;
import br.com.fantasylab.domain.model.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MatchRepositoryPort {
    List<Match> findByRound(Long roundId);
    Optional<Match> findById(Long id);
    List<Match> findAll();
    void saveAll(List<Match> matches);

    List<MatchEvent> findEventsByMatch(Long matchId);
    List<MatchEvent> findEventsByRound(Long roundId);
    List<MatchEvent> findRecentEventsByRound(Long roundId, Collection<EventType> types, int limit);
    PageResult<MatchEvent> findEvents(Long roundId, Long matchId, Collection<EventType> types, int page, int size);
    void saveEvents(List<MatchEvent> events);
    long countEvents();
    long countEventsByRound(Long roundId);
}
