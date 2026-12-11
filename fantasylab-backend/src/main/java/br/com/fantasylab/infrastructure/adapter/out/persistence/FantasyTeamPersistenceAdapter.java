package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.FantasyTeamEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.FantasyTeamJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class FantasyTeamPersistenceAdapter implements FantasyTeamRepositoryPort {

    private final FantasyTeamJpaRepository repository;

    public FantasyTeamPersistenceAdapter(FantasyTeamJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<FantasyTeam> findByUserId(Long userId) {
        return repository.findByUserId(userId).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<FantasyTeam> findById(Long id) {
        return repository.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public List<FantasyTeam> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public FantasyTeam save(FantasyTeam team) {
        FantasyTeamEntity entity = team.getId() == null ? new FantasyTeamEntity()
                : repository.findById(team.getId()).orElseThrow();
        return EntityMapper.toDomain(repository.saveAndFlush(EntityMapper.copy(team, entity)));
    }
}
