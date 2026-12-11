package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.RankingHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RankingHistoryJpaRepository extends JpaRepository<RankingHistoryEntity, Long> {
    List<RankingHistoryEntity> findByRoundIdOrderByPosition(Long roundId);
    List<RankingHistoryEntity> findByTeamIdOrderByRoundId(Long teamId);

    @Query("select r from RankingHistoryEntity r where r.roundId = (select max(x.roundId) from RankingHistoryEntity x) order by r.position")
    List<RankingHistoryEntity> findLatest();
}
