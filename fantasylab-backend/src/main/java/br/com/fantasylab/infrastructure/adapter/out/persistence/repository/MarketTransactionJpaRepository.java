package br.com.fantasylab.infrastructure.adapter.out.persistence.repository;

import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.MarketTransactionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MarketTransactionJpaRepository extends JpaRepository<MarketTransactionEntity, Long> {
    List<MarketTransactionEntity> findByTeamIdOrderByIdDesc(Long teamId, Pageable pageable);
}
