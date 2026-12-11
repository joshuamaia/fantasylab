package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.model.Championship;
import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.Lineup;
import br.com.fantasylab.domain.model.LineupPlayer;
import br.com.fantasylab.domain.model.LineupSnapshot;
import br.com.fantasylab.domain.model.MarketTransaction;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerAttributes;
import br.com.fantasylab.domain.model.RankingSnapshot;
import br.com.fantasylab.domain.model.Round;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.SnapshotPlayer;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.out.SimulationExecutionRepositoryPort.SimulationErrorRecord;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Maps persistence entities to domain models and back. Domain models never see JPA. */
public final class EntityMapper {

    private EntityMapper() {
    }

    /** Optimistic locking: the domain object must carry the version currently stored. */
    public static void checkVersion(Class<?> type, Long id, Long domainVersion, Long entityVersion) {
        if (domainVersion != null && !Objects.equals(domainVersion, entityVersion)) {
            throw new ObjectOptimisticLockingFailureException(type, id);
        }
    }

    // ---- users
    public static User toDomain(UserEntity e) {
        return new User(e.id, e.username, e.passwordHash, e.displayName, e.role);
    }

    public static UserEntity copy(User d, UserEntity e) {
        e.username = d.username();
        e.passwordHash = d.passwordHash();
        e.displayName = d.displayName();
        e.role = d.role();
        return e;
    }

    // ---- clubs
    public static Club toDomain(ClubEntity e) {
        return new Club(e.id, e.name, e.shortName, e.city, e.primaryColor, e.secondaryColor, e.crestPattern);
    }

    public static ClubEntity copy(Club d, ClubEntity e) {
        e.name = d.name();
        e.shortName = d.shortName();
        e.city = d.city();
        e.primaryColor = d.primaryColor();
        e.secondaryColor = d.secondaryColor();
        e.crestPattern = d.crestPattern();
        return e;
    }

    // ---- players
    public static Player toDomain(PlayerEntity e) {
        PlayerAttributesEntity a = e.attributes;
        PlayerAttributes attributes = new PlayerAttributes(a.attack, a.defense, a.creativity, a.discipline,
                a.finishing, a.goalkeeping, a.involvement);
        return new Player(e.id, e.clubId, e.name, e.position, e.age, e.shirtNumber, e.price, e.previousPrice,
                e.averageScore, e.lastScore, e.totalScore, e.gamesPlayed, e.status, e.statusRounds, e.avatarSeed,
                attributes, e.version);
    }

    public static PlayerEntity copy(Player d, PlayerEntity e) {
        checkVersion(Player.class, d.getId(), d.getVersion(), e.version);
        e.clubId = d.getClubId();
        e.name = d.getName();
        e.position = d.getPosition();
        e.age = d.getAge();
        e.shirtNumber = d.getShirtNumber();
        e.price = d.getPrice();
        e.previousPrice = d.getPreviousPrice();
        e.averageScore = d.getAverageScore();
        e.lastScore = d.getLastScore();
        e.totalScore = d.getTotalScore();
        e.gamesPlayed = d.getGamesPlayed();
        e.status = d.getStatus();
        e.statusRounds = d.getStatusRounds();
        e.avatarSeed = d.getAvatarSeed();
        if (e.attributes == null) {
            e.attributes = new PlayerAttributesEntity();
            e.attributes.player = e;
        }
        PlayerAttributes a = d.getAttributes();
        e.attributes.attack = (short) a.attack();
        e.attributes.defense = (short) a.defense();
        e.attributes.creativity = (short) a.creativity();
        e.attributes.discipline = (short) a.discipline();
        e.attributes.finishing = (short) a.finishing();
        e.attributes.goalkeeping = (short) a.goalkeeping();
        e.attributes.involvement = (short) a.involvement();
        return e;
    }

    // ---- championship / rounds / matches
    public static Championship toDomain(ChampionshipEntity e) {
        return new Championship(e.id, e.name, e.season, e.totalRounds, e.currentRound, e.marketOpen, e.seed,
                e.version);
    }

    public static ChampionshipEntity copy(Championship d, ChampionshipEntity e) {
        checkVersion(Championship.class, d.getId(), d.getVersion(), e.version);
        e.name = d.getName();
        e.season = d.getSeason();
        e.totalRounds = d.getTotalRounds();
        e.currentRound = d.getCurrentRound();
        e.marketOpen = d.isMarketOpen();
        e.seed = d.getSeed();
        return e;
    }

    public static Round toDomain(RoundEntity e) {
        return new Round(e.id, e.championshipId, e.number, e.status, e.startedAt, e.finishedAt, e.version);
    }

    public static RoundEntity copy(Round d, RoundEntity e) {
        checkVersion(Round.class, d.getId(), d.getVersion(), e.version);
        e.championshipId = d.getChampionshipId();
        e.number = d.getNumber();
        e.status = d.getStatus();
        e.startedAt = d.getStartedAt();
        e.finishedAt = d.getFinishedAt();
        return e;
    }

    public static Match toDomain(MatchEntity e) {
        return new Match(e.id, e.roundId, e.homeClubId, e.awayClubId, e.homeScore, e.awayScore, e.status,
                e.currentMinute, e.version);
    }

    public static MatchEntity copy(Match d, MatchEntity e) {
        checkVersion(Match.class, d.getId(), d.getVersion(), e.version);
        e.roundId = d.getRoundId();
        e.homeClubId = d.getHomeClubId();
        e.awayClubId = d.getAwayClubId();
        e.homeScore = d.getHomeScore();
        e.awayScore = d.getAwayScore();
        e.status = d.getStatus();
        e.currentMinute = d.getCurrentMinute();
        return e;
    }

    // ---- fantasy teams and lineups
    public static FantasyTeam toDomain(FantasyTeamEntity e) {
        return new FantasyTeam(e.id, e.userId, e.name, e.balance, e.totalPoints, e.lastRoundPoints, e.version);
    }

    public static FantasyTeamEntity copy(FantasyTeam d, FantasyTeamEntity e) {
        checkVersion(FantasyTeam.class, d.getId(), d.getVersion(), e.version);
        e.userId = d.getUserId();
        e.name = d.getName();
        e.balance = d.getBalance();
        e.totalPoints = d.getTotalPoints();
        e.lastRoundPoints = d.getLastRoundPoints();
        return e;
    }

    public static Lineup toDomain(LineupEntity e) {
        return new Lineup(e.id, e.teamId, Formation.valueOf(e.formation), e.captainId, e.status,
                e.players.stream().map(p -> new LineupPlayer(p.playerId, p.position, p.purchasePrice)).toList(),
                e.version);
    }

    public static LineupEntity copy(Lineup d, LineupEntity e) {
        checkVersion(Lineup.class, d.getId(), d.getVersion(), e.version);
        e.teamId = d.getTeamId();
        e.formation = d.getFormation().name();
        e.captainId = d.getCaptainId();
        e.status = d.getStatus();
        Set<Long> wanted = d.getPlayers().stream().map(LineupPlayer::playerId).collect(Collectors.toSet());
        e.players.removeIf(p -> !wanted.contains(p.playerId));
        Set<Long> existing = e.players.stream().map(p -> p.playerId).collect(Collectors.toSet());
        for (LineupPlayer lp : d.getPlayers()) {
            if (!existing.contains(lp.playerId())) {
                LineupPlayerEntity pe = new LineupPlayerEntity();
                pe.lineup = e;
                pe.playerId = lp.playerId();
                pe.position = lp.position();
                pe.purchasePrice = lp.purchasePrice();
                e.players.add(pe);
            }
        }
        return e;
    }

    public static LineupSnapshot toDomain(LineupSnapshotEntity e) {
        return new LineupSnapshot(e.id, e.roundId, e.teamId, Formation.valueOf(e.formation), e.captainId,
                e.teamValue, e.players.stream().map(p -> new SnapshotPlayer(p.playerId, p.playerName, p.clubId,
                p.position, p.price)).toList());
    }

    public static LineupSnapshotEntity newEntity(LineupSnapshot d) {
        LineupSnapshotEntity e = new LineupSnapshotEntity();
        e.roundId = d.roundId();
        e.teamId = d.teamId();
        e.formation = d.formation().name();
        e.captainId = d.captainId();
        e.teamValue = d.teamValue();
        for (SnapshotPlayer sp : d.players()) {
            LineupSnapshotPlayerEntity pe = new LineupSnapshotPlayerEntity();
            pe.snapshot = e;
            pe.playerId = sp.playerId();
            pe.playerName = sp.playerName();
            pe.clubId = sp.clubId();
            pe.position = sp.position();
            pe.price = sp.price();
            e.players.add(pe);
        }
        return e;
    }

    // ---- ranking / transactions / simulation
    public static RankingSnapshot toDomain(RankingHistoryEntity e, Map<Long, Integer> roundNumbers) {
        return new RankingSnapshot(e.roundId, roundNumbers.getOrDefault(e.roundId, 0), e.teamId, e.position,
                e.roundPoints, e.totalPoints, e.patrimony);
    }

    public static RankingHistoryEntity newEntity(RankingSnapshot d) {
        RankingHistoryEntity e = new RankingHistoryEntity();
        e.roundId = d.roundId();
        e.teamId = d.teamId();
        e.position = d.position();
        e.roundPoints = d.roundPoints();
        e.totalPoints = d.totalPoints();
        e.patrimony = d.patrimony();
        return e;
    }

    public static Long roundId(RankingHistoryEntity e) {
        return e.roundId;
    }

    public static MarketTransaction toDomain(MarketTransactionEntity e) {
        return new MarketTransaction(e.id, e.teamId, e.playerId, e.roundNumber, e.type, e.price, e.balanceAfter,
                e.createdAt);
    }

    public static MarketTransactionEntity newEntity(MarketTransaction d) {
        MarketTransactionEntity e = new MarketTransactionEntity();
        e.teamId = d.teamId();
        e.playerId = d.playerId();
        e.roundNumber = d.roundNumber();
        e.type = d.type();
        e.price = d.price();
        e.balanceAfter = d.balanceAfter();
        e.createdAt = d.createdAt();
        return e;
    }

    public static SimulationExecution toDomain(SimulationExecutionEntity e) {
        return new SimulationExecution(e.id, e.roundId, e.status, e.speed, e.currentMinute, e.startedAt,
                e.finishedAt, e.lastProgressAt, e.errorMessage, e.attempts, e.startedBy, e.version);
    }

    public static SimulationExecutionEntity copy(SimulationExecution d, SimulationExecutionEntity e) {
        checkVersion(SimulationExecution.class, d.getId(), d.getVersion(), e.version);
        e.roundId = d.getRoundId();
        e.status = d.getStatus();
        e.speed = d.getSpeed();
        e.currentMinute = d.getCurrentMinute();
        e.startedAt = d.getStartedAt();
        e.finishedAt = d.getFinishedAt();
        e.lastProgressAt = d.getLastProgressAt();
        e.errorMessage = d.getErrorMessage();
        e.attempts = d.getAttempts();
        e.startedBy = d.getStartedBy();
        return e;
    }

    public static SimulationErrorRecord toDomain(SimulationErrorEntity e) {
        return new SimulationErrorRecord(e.id, e.executionId, e.roundId, e.message, e.occurredAt);
    }

    public static SimulationErrorEntity newError(Long executionId, Long roundId, String message,
                                                java.time.Instant occurredAt) {
        SimulationErrorEntity e = new SimulationErrorEntity();
        e.executionId = executionId;
        e.roundId = roundId;
        e.message = message;
        e.occurredAt = occurredAt;
        return e;
    }

    public static ScoringRuleEntity newRule(br.com.fantasylab.domain.model.ScoringRule rule) {
        ScoringRuleEntity e = new ScoringRuleEntity();
        e.eventType = rule.eventType();
        e.points = rule.points();
        return e;
    }

    public static void updateRule(ScoringRuleEntity e, java.math.BigDecimal points) {
        e.points = points;
    }

    public static br.com.fantasylab.domain.model.ScoringRule toDomain(ScoringRuleEntity e) {
        return new br.com.fantasylab.domain.model.ScoringRule(e.eventType, e.points);
    }

    public static br.com.fantasylab.domain.model.ScoringRule toDomain(ScoringRuleSnapshotEntity e) {
        return new br.com.fantasylab.domain.model.ScoringRule(e.eventType, e.points);
    }

    public static ScoringRuleSnapshotEntity newSnapshot(Long roundId, br.com.fantasylab.domain.model.ScoringRule r) {
        ScoringRuleSnapshotEntity e = new ScoringRuleSnapshotEntity();
        e.roundId = roundId;
        e.eventType = r.eventType();
        e.points = r.points();
        return e;
    }

    public static br.com.fantasylab.domain.enums.EventType eventType(ScoringRuleEntity e) {
        return e.eventType;
    }

    public static Long id(Object entity) {
        return switch (entity) {
            case UserEntity u -> u.id;
            case ClubEntity c -> c.id;
            case PlayerEntity p -> p.id;
            case ChampionshipEntity c -> c.id;
            case RoundEntity r -> r.id;
            case MatchEntity m -> m.id;
            case FantasyTeamEntity t -> t.id;
            case LineupEntity l -> l.id;
            case SimulationExecutionEntity s -> s.id;
            default -> throw new IllegalArgumentException("Unsupported entity " + entity.getClass());
        };
    }
}
