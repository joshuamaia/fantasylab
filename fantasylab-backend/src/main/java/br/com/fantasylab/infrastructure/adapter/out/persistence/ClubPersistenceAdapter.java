package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.port.out.ClubRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.ClubEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.ClubJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class ClubPersistenceAdapter implements ClubRepositoryPort {

    private final ClubJpaRepository repository;

    public ClubPersistenceAdapter(ClubJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Club> findAll() {
        return repository.findAll().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public Optional<Club> findById(Long id) {
        return repository.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public List<Club> saveAll(List<Club> clubs) {
        List<ClubEntity> entities = clubs.stream().map(c -> EntityMapper.copy(c,
                c.id() == null ? new ClubEntity() : repository.findById(c.id()).orElseThrow())).toList();
        return repository.saveAllAndFlush(entities).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public long count() {
        return repository.count();
    }
}
