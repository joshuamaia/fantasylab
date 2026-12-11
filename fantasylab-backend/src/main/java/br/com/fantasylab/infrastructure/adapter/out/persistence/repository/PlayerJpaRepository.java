package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.PlayerEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PlayerJpaRepository extends JpaRepository<PlayerEntity, Long>, JpaSpecificationExecutor<PlayerEntity> {

    List<PlayerEntity> findByClubIdOrderById(Long clubId);

    @Query("select p from PlayerEntity p order by (p.price - p.previousPrice) desc, p.id")
    List<PlayerEntity> findTopValued(Pageable pageable);

    @Query("select p from PlayerEntity p where p.gamesPlayed > 0 order by p.lastScore desc, p.averageScore desc, p.id")
    List<PlayerEntity> findTopScorers(Pageable pageable);
}
