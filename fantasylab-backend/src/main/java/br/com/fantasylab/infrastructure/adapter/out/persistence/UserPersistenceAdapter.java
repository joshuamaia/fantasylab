package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.UserEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.UserJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository repository;

    public UserPersistenceAdapter(UserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return repository.findByUsername(username).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<User> findById(Long id) {
        return repository.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public List<User> findAll() {
        return repository.findAll().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public User save(User user) {
        UserEntity entity = user.id() == null ? new UserEntity() : repository.findById(user.id()).orElseThrow();
        return EntityMapper.toDomain(repository.saveAndFlush(EntityMapper.copy(user, entity)));
    }
}
