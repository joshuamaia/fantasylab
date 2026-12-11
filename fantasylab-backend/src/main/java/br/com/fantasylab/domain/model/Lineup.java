package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.LineupStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Current lineup of a fantasy team. Encapsulates all lineup composition rules:
 * no duplicates, positions bounded by the formation, captain inside the lineup
 * and confirmation only with exactly 11 players matching the formation.
 */
public class Lineup {

    private final Long id;
    private final Long teamId;
    private Formation formation;
    private Long captainId;
    private LineupStatus status;
    private final List<LineupPlayer> players;
    private final Long version;

    public Lineup(Long id, Long teamId, Formation formation, Long captainId, LineupStatus status,
                  List<LineupPlayer> players, Long version) {
        this.id = id;
        this.teamId = teamId;
        this.formation = formation;
        this.captainId = captainId;
        this.status = status;
        this.players = new ArrayList<>(players);
        this.version = version;
    }

    public static Lineup empty(Long teamId, Formation formation) {
        return new Lineup(null, teamId, formation, null, LineupStatus.DRAFT, List.of(), null);
    }

    public void addPlayer(Player player) {
        if (contains(player.getId())) {
            throw new BusinessException(ErrorCode.PLAYER_ALREADY_IN_LINEUP,
                    "Player " + player.getName() + " is already in the lineup", Map.of("player", player.getName()));
        }
        if (!player.getStatus().canBeHired()) {
            throw new BusinessException(ErrorCode.PLAYER_NOT_AVAILABLE,
                    "Player " + player.getName() + " is not available (" + player.getStatus() + ")",
                    Map.of("player", player.getName(), "status", player.getStatus().name()));
        }
        int used = countByPosition().getOrDefault(player.getPosition(), 0);
        int allowed = formation.slotsFor(player.getPosition());
        if (used >= allowed) {
            throw new BusinessException(ErrorCode.POSITION_FULL,
                    "Formation " + formation.label() + " allows " + allowed + " player(s) at " + player.getPosition(),
                    Map.of("position", player.getPosition().name(), "allowed", allowed, "formation", formation.label()));
        }
        players.add(new LineupPlayer(player.getId(), player.getPosition(), player.getPrice()));
        status = LineupStatus.DRAFT;
    }

    public LineupPlayer removePlayer(Long playerId) {
        LineupPlayer removed = find(playerId).orElseThrow(() -> new BusinessException(ErrorCode.PLAYER_NOT_IN_LINEUP,
                "Player " + playerId + " is not in the lineup", Map.of("playerId", playerId)));
        players.remove(removed);
        if (playerId.equals(captainId)) {
            captainId = null;
        }
        status = LineupStatus.DRAFT;
        return removed;
    }

    /**
     * Changes the formation keeping every player. Returns the positions that need
     * adjustment (positive = players to remove, negative = open slots).
     */
    public Map<Position, Integer> changeFormation(Formation newFormation) {
        this.formation = newFormation;
        this.status = LineupStatus.DRAFT;
        return pendingAdjustments();
    }

    /** Difference between players in each position and the slots in the formation. */
    public Map<Position, Integer> pendingAdjustments() {
        Map<Position, Integer> counts = countByPosition();
        Map<Position, Integer> result = new EnumMap<>(Position.class);
        for (Position p : Position.values()) {
            int diff = counts.getOrDefault(p, 0) - formation.slotsFor(p);
            if (diff != 0) {
                result.put(p, diff);
            }
        }
        return result;
    }

    /** Positions holding more players than the formation allows. */
    public Map<Position, Integer> excessPositions() {
        Map<Position, Integer> result = new EnumMap<>(Position.class);
        pendingAdjustments().forEach((p, diff) -> {
            if (diff > 0) {
                result.put(p, diff);
            }
        });
        return result;
    }

    public void chooseCaptain(Long playerId) {
        if (!contains(playerId)) {
            throw new BusinessException(ErrorCode.CAPTAIN_NOT_IN_LINEUP,
                    "Captain must be one of the lineup players", Map.of("playerId", playerId));
        }
        this.captainId = playerId;
        this.status = LineupStatus.DRAFT;
    }

    /** Validates the lineup and marks it as confirmed for the next round. */
    public void confirm() {
        validateComplete();
        this.status = LineupStatus.CONFIRMED;
    }

    public void saveAsDraft() {
        this.status = LineupStatus.DRAFT;
    }

    public void validateComplete() {
        if (players.size() != Formation.STARTERS) {
            throw new BusinessException(ErrorCode.LINEUP_INCOMPLETE,
                    "A lineup needs exactly 11 players (current: " + players.size() + ")",
                    Map.of("count", players.size()));
        }
        if (!pendingAdjustments().isEmpty()) {
            throw new BusinessException(ErrorCode.LINEUP_POSITIONS_MISMATCH,
                    "Players do not match formation " + formation.label(), Map.of("formation", formation.label()));
        }
        if (captainId == null) {
            throw new BusinessException(ErrorCode.CAPTAIN_REQUIRED, "Choose a captain before confirming");
        }
        if (!contains(captainId)) {
            throw new BusinessException(ErrorCode.CAPTAIN_NOT_IN_LINEUP, "Captain must be one of the lineup players");
        }
    }

    public boolean isValidForRound() {
        try {
            validateComplete();
            return status == LineupStatus.CONFIRMED;
        } catch (BusinessException e) {
            return false;
        }
    }

    public boolean contains(Long playerId) {
        return find(playerId).isPresent();
    }

    public Optional<LineupPlayer> find(Long playerId) {
        return players.stream().filter(p -> p.playerId().equals(playerId)).findFirst();
    }

    public Map<Position, Integer> countByPosition() {
        Map<Position, Integer> counts = new EnumMap<>(Position.class);
        players.forEach(p -> counts.merge(p.position(), 1, Integer::sum));
        return counts;
    }

    public List<Long> playerIds() {
        return players.stream().map(LineupPlayer::playerId).toList();
    }

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public Formation getFormation() { return formation; }
    public Long getCaptainId() { return captainId; }
    public LineupStatus getStatus() { return status; }
    public List<LineupPlayer> getPlayers() { return List.copyOf(players); }
    public Long getVersion() { return version; }
}
