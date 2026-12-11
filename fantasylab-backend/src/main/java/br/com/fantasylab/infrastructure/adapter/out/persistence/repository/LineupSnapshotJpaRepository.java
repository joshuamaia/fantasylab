package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.LineupSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LineupSnapshotJpaRepository extends JpaRepository<LineupSnapshotEntity, Long> {
    List<LineupSnapshotEntity> findByRoundIdOrderById(Long roundId);
    Optional<LineupSnapshotEntity> findByRoundIdAndTeamId(Long roundId, Long teamId);
    List<LineupSnapshotEntity> findByTeamIdOrderByRoundId(Long teamId);
    boolean existsByRoundIdAndTeamId(Long roundId, Long teamId);
}
