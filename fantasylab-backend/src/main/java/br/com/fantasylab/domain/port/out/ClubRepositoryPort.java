package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.Club;

import java.util.List;
import java.util.Optional;

public interface ClubRepositoryPort {
    List<Club> findAll();
    Optional<Club> findById(Long id);
    List<Club> saveAll(List<Club> clubs);
    long count();
}
