package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.PageResult;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerFilter;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerRepositoryPort {
    Optional<Player> findById(Long id);
    List<Player> findByIds(Collection<Long> ids);
    List<Player> findByClubId(Long clubId);
    List<Player> findAll();
    PageResult<Player> search(PlayerFilter filter);
    List<Player> topValued(int limit);
    List<Player> topScorers(int limit);
    Player save(Player player);
    List<Player> saveAll(List<Player> players);
}
