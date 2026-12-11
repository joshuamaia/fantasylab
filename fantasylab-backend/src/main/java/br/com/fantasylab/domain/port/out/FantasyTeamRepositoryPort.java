package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.FantasyTeam;

import java.util.List;
import java.util.Optional;

public interface FantasyTeamRepositoryPort {
    Optional<FantasyTeam> findByUserId(Long userId);
    Optional<FantasyTeam> findById(Long id);
    List<FantasyTeam> findAll();
    FantasyTeam save(FantasyTeam team);
}
