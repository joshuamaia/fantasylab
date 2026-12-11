package br.com.fantasylab.infrastructure.adapter.out.persistence;

import br.com.fantasylab.domain.model.PageResult;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerFilter;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.EntityMapper;
import br.com.fantasylab.infrastructure.adapter.out.persistence.entity.PlayerEntity;
import br.com.fantasylab.infrastructure.adapter.out.persistence.repository.PlayerJpaRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PlayerPersistenceAdapter implements PlayerRepositoryPort {

    private static final Map<String, String> SORTABLE = Map.of(
            "name", "name", "price", "price", "averageScore", "averageScore", "lastScore", "lastScore",
            "totalScore", "totalScore", "age", "age");

    private final PlayerJpaRepository repository;

    public PlayerPersistenceAdapter(PlayerJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Player> findById(Long id) {
        return repository.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public List<Player> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(ids).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public List<Player> findByClubId(Long clubId) {
        return repository.findByClubIdOrderById(clubId).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public List<Player> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public PageResult<Player> search(PlayerFilter f) {
        int size = Math.clamp(f.size(), 1, 100);
        int page = Math.max(0, f.page());
        boolean byVariation = "variation".equals(f.sortField());
        Sort sort = Sort.unsorted();
        if (!byVariation) {
            String field = SORTABLE.getOrDefault(f.sortField(), "price");
            sort = Sort.by(f.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC, field).and(Sort.by("id"));
        }
        Specification<PlayerEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (f.name() != null && !f.name().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + f.name().trim().toLowerCase() + "%"));
            }
            if (f.clubId() != null) {
                predicates.add(cb.equal(root.get("clubId"), f.clubId()));
            }
            if (f.position() != null) {
                predicates.add(cb.equal(root.get("position"), f.position()));
            }
            if (f.status() != null) {
                predicates.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), f.minPrice()));
            }
            if (f.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), f.maxPrice()));
            }
            if (f.minAverage() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("averageScore"), f.minAverage()));
            }
            Expression<BigDecimal> variation = cb.diff(root.get("price"), root.get("previousPrice"));
            if (f.onlyValued()) {
                predicates.add(cb.greaterThan(variation, BigDecimal.ZERO));
            }
            if (byVariation && query != null && query.getResultType() != Long.class) {
                query.orderBy(f.ascending() ? cb.asc(variation) : cb.desc(variation), cb.asc(root.get("id")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<PlayerEntity> result = repository.findAll(spec, PageRequest.of(page, size, sort));
        return new PageResult<>(result.getContent().stream().map(EntityMapper::toDomain).toList(), page, size,
                result.getTotalElements());
    }

    @Override
    public List<Player> topValued(int limit) {
        return repository.findTopValued(PageRequest.of(0, limit)).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public List<Player> topScorers(int limit) {
        return repository.findTopScorers(PageRequest.of(0, limit)).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public Player save(Player player) {
        PlayerEntity entity = player.getId() == null ? new PlayerEntity()
                : repository.findById(player.getId()).orElseThrow();
        return EntityMapper.toDomain(repository.saveAndFlush(EntityMapper.copy(player, entity)));
    }

    @Override
    public List<Player> saveAll(List<Player> players) {
        Map<Long, PlayerEntity> existing = repository.findAllById(players.stream().map(Player::getId)
                        .filter(java.util.Objects::nonNull).toList()).stream()
                .collect(Collectors.toMap(EntityMapper::id, Function.identity()));
        List<PlayerEntity> entities = players.stream().map(p -> EntityMapper.copy(p,
                p.getId() == null ? new PlayerEntity() : existing.get(p.getId()))).toList();
        return repository.saveAllAndFlush(entities).stream().map(EntityMapper::toDomain).toList();
    }
}
