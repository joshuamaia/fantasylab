package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.port.out.LineupRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.LineupEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.LineupJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class LineupPersistenceAdapter implements LineupRepositoryPort {

    private final LineupJpaRepository repository;

    public LineupPersistenceAdapter(LineupJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Lineup> findByTeamId(Long teamId) {
        return repository.findByTeamId(teamId).map(EntityMapper::toDomain);
    }

    @Override
    public List<Lineup> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public Lineup save(Lineup lineup) {
        LineupEntity entity = lineup.getId() != null ? repository.findById(lineup.getId()).orElseThrow()
                : repository.findByTeamId(lineup.getTeamId()).orElseGet(LineupEntity::new);
        return EntityMapper.toDomain(repository.saveAndFlush(EntityMapper.copy(lineup, entity)));
    }
}
