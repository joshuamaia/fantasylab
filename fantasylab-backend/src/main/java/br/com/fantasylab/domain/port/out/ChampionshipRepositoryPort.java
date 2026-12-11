package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Fixture;
import br.com.fantasylab.domain.model.Round;

import java.util.List;
import java.util.Optional;

public interface ChampionshipRepositoryPort {
    Optional<Championship> findCurrent();

    /** Loads the championship with a pessimistic lock to serialize market and simulation changes. */
    Optional<Championship> findCurrentForUpdate();

    Championship save(Championship championship);

    Championship create(Championship championship, List<Fixture> fixtures);

    List<Round> findRounds(Long championshipId);

    Optional<Round> findRound(Long championshipId, int number);

    Optional<Round> findRoundById(Long roundId);

    Round saveRound(Round round);
}
