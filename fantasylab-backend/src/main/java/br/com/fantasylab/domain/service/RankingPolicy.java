package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.RankingCandidate;
import br.com.fantasylab.domain.model.RankingEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ranking rules. General ranking tie-breakers:
 * 1) higher score in the last finished round, 2) higher patrimony, 3) team id (deterministic).
 */
public class RankingPolicy {

    public static final Comparator<RankingCandidate> GENERAL = Comparator
            .comparing(RankingCandidate::totalPoints).reversed()
            .thenComparing(RankingCandidate::lastRoundPoints, Comparator.reverseOrder())
            .thenComparing(RankingCandidate::patrimony, Comparator.reverseOrder())
            .thenComparing(RankingCandidate::teamId);

    public static final Comparator<RankingCandidate> ROUND = Comparator
            .comparing(RankingCandidate::lastRoundPoints).reversed()
            .thenComparing(RankingCandidate::totalPoints, Comparator.reverseOrder())
            .thenComparing(RankingCandidate::patrimony, Comparator.reverseOrder())
            .thenComparing(RankingCandidate::teamId);

    public static final Comparator<RankingCandidate> PATRIMONY = Comparator
            .comparing(RankingCandidate::patrimony).reversed()
            .thenComparing(RankingCandidate::totalPoints, Comparator.reverseOrder())
            .thenComparing(RankingCandidate::teamId);

    public List<RankingEntry> rank(List<RankingCandidate> candidates, Comparator<RankingCandidate> order) {
        List<RankingCandidate> sorted = new ArrayList<>(candidates);
        sorted.sort(order);
        List<RankingEntry> result = new ArrayList<>(sorted.size());
        for (int i = 0; i < sorted.size(); i++) {
            RankingCandidate c = sorted.get(i);
            result.add(new RankingEntry(i + 1, c.teamId(), c.totalPoints(), c.lastRoundPoints(), c.patrimony()));
        }
        return result;
    }

    public List<RankingEntry> general(List<RankingCandidate> candidates) {
        return rank(candidates, GENERAL);
    }
}
