package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Picks the starting eleven of a real (fictional) club. Injured and suspended players never
 * play; doubtful players have a 50% chance. The choice is deterministic for a given seed.
 */
public class SquadSelector {

    public static final int BENCH_SIZE = 7;

    public Squad select(Long clubId, List<Player> clubPlayers, SplittableRandom rng) {
        List<Player> sorted = new ArrayList<>(clubPlayers);
        sorted.sort(Comparator.comparing(Player::getId));
        List<Player> eligible = new ArrayList<>();
        for (Player p : sorted) {
            if (p.getStatus() == PlayerStatus.AVAILABLE) {
                eligible.add(p);
            } else if (p.getStatus() == PlayerStatus.DOUBTFUL && rng.nextDouble() < 0.5) {
                eligible.add(p);
            }
        }
        Formation formation = rng.nextBoolean() ? Formation.F_4_3_3 : Formation.F_4_4_2;
        eligible.sort(Comparator.comparingInt(Player::overall).reversed().thenComparing(Player::getId));

        List<Player> starters = new ArrayList<>();
        for (Position position : Position.values()) {
            int needed = formation.slotsFor(position);
            for (Player p : eligible) {
                if (needed == 0) {
                    break;
                }
                if (p.getPosition() == position && !starters.contains(p)) {
                    starters.add(p);
                    needed--;
                }
            }
        }
        // Fill missing slots (e.g. many injuries) with the best remaining outfield players.
        for (Player p : eligible) {
            if (starters.size() >= Formation.STARTERS) {
                break;
            }
            boolean hasKeeper = starters.stream().anyMatch(s -> s.getPosition() == Position.GOALKEEPER);
            if (!starters.contains(p) && (p.getPosition() != Position.GOALKEEPER || !hasKeeper)) {
                starters.add(p);
            }
        }
        List<Player> bench = eligible.stream().filter(p -> !starters.contains(p)).limit(BENCH_SIZE).toList();
        return new Squad(clubId, List.copyOf(starters), bench);
    }
}
