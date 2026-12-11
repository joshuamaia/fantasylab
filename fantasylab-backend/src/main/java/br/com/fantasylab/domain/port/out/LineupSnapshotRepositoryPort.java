package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.LineupSnapshot;

import java.util.List;
import java.util.Optional;

public interface LineupSnapshotRepositoryPort {
    List<LineupSnapshot> findByRound(Long roundId);
    Optional<LineupSnapshot> findByRoundAndTeam(Long roundId, Long teamId);
    List<LineupSnapshot> findByTeam(Long teamId);
    boolean exists(Long roundId, Long teamId);
    LineupSnapshot save(LineupSnapshot snapshot);
}
