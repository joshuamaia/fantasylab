package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.Lineup;

import java.util.List;
import java.util.Optional;

public interface LineupRepositoryPort {
    Optional<Lineup> findByTeamId(Long teamId);
    List<Lineup> findAll();
    Lineup save(Lineup lineup);
}
