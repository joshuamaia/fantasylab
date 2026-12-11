package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mutable state of a match: who is on the pitch, cards, substitutions and score. It is rebuilt
 * from the persisted events whenever a simulation tick (or a resumed simulation) runs, which
 * makes the generation of the following minutes deterministic and free of duplicates.
 */
public class MatchState {

    public static final int MAX_SUBSTITUTIONS = 3;

    /** Participation of one player in the match. */
    public static final class Participation {
        private final Player player;
        private final Long clubId;
        private final int enteredAt;
        private Integer leftAt;
        private int yellowCards;
        private boolean sentOff;

        Participation(Player player, Long clubId, int enteredAt) {
            this.player = player;
            this.clubId = clubId;
            this.enteredAt = enteredAt;
        }

        public Player player() { return player; }
        public Long clubId() { return clubId; }
        public int enteredAt() { return enteredAt; }
        public Integer leftAt() { return leftAt; }
        public int yellowCards() { return yellowCards; }
        public boolean sentOff() { return sentOff; }
        public boolean onPitch() { return leftAt == null; }

        public int minutesPlayed(int currentMinute) {
            int end = leftAt == null ? currentMinute : leftAt;
            return Math.max(0, end - enteredAt);
        }
    }

    private final Long matchId;
    private final Long homeClubId;
    private final Long awayClubId;
    private final Map<Long, Participation> participations = new LinkedHashMap<>();
    private final Map<Long, List<Player>> bench = new HashMap<>();
    private final Map<Long, Integer> goals = new HashMap<>();
    private final Map<Long, Integer> substitutions = new HashMap<>();
    private int lastSequence;
    private int minute;

    public MatchState(Long matchId, Squad home, Squad away) {
        this.matchId = matchId;
        this.homeClubId = home.clubId();
        this.awayClubId = away.clubId();
        for (Squad squad : List.of(home, away)) {
            squad.starters().forEach(p -> participations.put(p.getId(), new Participation(p, squad.clubId(), 0)));
            bench.put(squad.clubId(), new ArrayList<>(squad.bench()));
            goals.put(squad.clubId(), 0);
            substitutions.put(squad.clubId(), 0);
        }
    }

    /** Applies an event (new or persisted) to the state. */
    public void apply(SimEvent e) {
        lastSequence = Math.max(lastSequence, e.sequence());
        minute = Math.max(minute, e.minute());
        switch (e.type()) {
            case GOAL -> goals.merge(e.clubId(), 1, Integer::sum);
            case OWN_GOAL -> goals.merge(opponentOf(e.clubId()), 1, Integer::sum);
            case YELLOW_CARD -> participation(e.playerId()).yellowCards++;
            case RED_CARD -> {
                Participation p = participation(e.playerId());
                p.sentOff = true;
                p.leftAt = e.minute();
            }
            case SUBSTITUTION -> {
                Participation out = participation(e.relatedPlayerId());
                out.leftAt = e.minute();
                List<Player> clubBench = bench.get(e.clubId());
                Player in = clubBench.stream().filter(p -> p.getId().equals(e.playerId())).findFirst()
                        .orElseThrow(() -> new IllegalStateException("Substitute not on bench: " + e.playerId()));
                clubBench.remove(in);
                participations.put(in.getId(), new Participation(in, e.clubId(), e.minute()));
                substitutions.merge(e.clubId(), 1, Integer::sum);
            }
            default -> {
                // scoring-only events do not change the state
            }
        }
    }

    public int nextSequence() {
        return ++lastSequence;
    }

    public void advanceTo(int newMinute) {
        this.minute = Math.max(minute, newMinute);
    }

    public Participation participation(Long playerId) {
        Participation p = participations.get(playerId);
        if (p == null) {
            throw new IllegalStateException("Player " + playerId + " is not part of match " + matchId);
        }
        return p;
    }

    public boolean isOnPitch(Long playerId) {
        Participation p = participations.get(playerId);
        return p != null && p.onPitch();
    }

    public List<Player> onPitch(Long clubId) {
        return participations.values().stream()
                .filter(p -> p.clubId.equals(clubId) && p.onPitch())
                .map(Participation::player).toList();
    }

    public Player goalkeeperOnPitch(Long clubId) {
        return onPitch(clubId).stream().filter(p -> p.getPosition() == Position.GOALKEEPER).findFirst().orElse(null);
    }

    public List<Player> bench(Long clubId) {
        return List.copyOf(bench.get(clubId));
    }

    public int substitutionsUsed(Long clubId) {
        return substitutions.getOrDefault(clubId, 0);
    }

    public Long opponentOf(Long clubId) {
        return clubId.equals(homeClubId) ? awayClubId : homeClubId;
    }

    public int goals(Long clubId) {
        return goals.getOrDefault(clubId, 0);
    }

    public int homeGoals() { return goals(homeClubId); }
    public int awayGoals() { return goals(awayClubId); }
    public Long matchId() { return matchId; }
    public Long homeClubId() { return homeClubId; }
    public Long awayClubId() { return awayClubId; }
    public int minute() { return minute; }
    public int lastSequence() { return lastSequence; }

    public Collection<Participation> participations() {
        return participations.values();
    }

    public static boolean isScoringEvent(EventType type) {
        return type.isScoring();
    }
}
