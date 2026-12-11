package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.RoundEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoundJpaRepository extends JpaRepository<RoundEntity, Long> {
    List<RoundEntity> findByChampionshipIdOrderByNumber(Long championshipId);
    Optional<RoundEntity> findByChampionshipIdAndNumber(Long championshipId, int number);
}
