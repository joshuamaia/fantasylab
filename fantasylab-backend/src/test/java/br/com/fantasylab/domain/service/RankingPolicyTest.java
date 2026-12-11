package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.RankingCandidate;
import br.com.fantasylab.domain.model.RankingEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RankingPolicyTest {

    private final RankingPolicy policy = new RankingPolicy();

    private RankingCandidate c(long id, String total, String last, String patrimony) {
        return new RankingCandidate(id, new BigDecimal(total), new BigDecimal(last), new BigDecimal(patrimony));
    }

    @Test
    @DisplayName("orders by accumulated points")
    void byTotal() {
        List<RankingEntry> r = policy.general(List.of(c(1, "10", "1", "100"), c(2, "30", "1", "100"),
                c(3, "20", "1", "100")));
        assertThat(r).extracting(RankingEntry::teamId).containsExactly(2L, 3L, 1L);
        assertThat(r).extracting(RankingEntry::position).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("tie-breaker 1: higher score in the last finished round")
    void tieLastRound() {
        List<RankingEntry> r = policy.general(List.of(c(1, "50", "10", "100"), c(2, "50", "20", "90")));
        assertThat(r).extracting(RankingEntry::teamId).containsExactly(2L, 1L);
    }

    @Test
    @DisplayName("tie-breaker 2: higher patrimony")
    void tiePatrimony() {
        List<RankingEntry> r = policy.general(List.of(c(1, "50", "10", "100"), c(2, "50", "10", "120")));
        assertThat(r).extracting(RankingEntry::teamId).containsExactly(2L, 1L);
    }

    @Test
    @DisplayName("tie-breaker 3: participant id (deterministic)")
    void tieId() {
        List<RankingEntry> r = policy.general(List.of(c(7, "50", "10", "100"), c(3, "50", "10", "100")));
        assertThat(r).extracting(RankingEntry::teamId).containsExactly(3L, 7L);
    }

    @Test
    @DisplayName("round and patrimony rankings use their own criteria")
    void otherRankings() {
        List<RankingCandidate> list = List.of(c(1, "80", "5", "100"), c(2, "40", "30", "130"));
        assertThat(policy.rank(list, RankingPolicy.ROUND)).extracting(RankingEntry::teamId).containsExactly(2L, 1L);
        assertThat(policy.rank(list, RankingPolicy.PATRIMONY)).extracting(RankingEntry::teamId)
                .containsExactly(2L, 1L);
        assertThat(policy.general(list)).extracting(RankingEntry::teamId).containsExactly(1L, 2L);
    }
}
