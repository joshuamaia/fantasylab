package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.model.Fixture;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.StandingRow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleGeneratorTest {

    private final List<Long> clubs = LongStream.rangeClosed(1, 20).boxed().toList();

    @Test
    @DisplayName("38 rounds with 10 matches, every club playing once per round")
    void structure() {
        List<Fixture> fixtures = new ScheduleGenerator().generate(clubs, 42L);
        assertThat(fixtures).hasSize(380);
        Map<Integer, List<Fixture>> byRound = fixtures.stream().collect(Collectors.groupingBy(Fixture::round));
        assertThat(byRound).hasSize(38);
        byRound.values().forEach(round -> {
            assertThat(round).hasSize(10);
            Set<Long> seen = new HashSet<>();
            round.forEach(f -> {
                assertThat(seen.add(f.homeClubId())).isTrue();
                assertThat(seen.add(f.awayClubId())).isTrue();
            });
            assertThat(seen).hasSize(20);
        });
    }

    @Test
    @DisplayName("each pair meets twice, home and away")
    void homeAndAway() {
        List<Fixture> fixtures = new ScheduleGenerator().generate(clubs, 42L);
        Set<String> pairs = fixtures.stream().map(f -> f.homeClubId() + "-" + f.awayClubId())
                .collect(Collectors.toSet());
        assertThat(pairs).hasSize(380);
        fixtures.forEach(f -> assertThat(pairs).contains(f.awayClubId() + "-" + f.homeClubId()));
    }

    @Test
    @DisplayName("is deterministic for a seed")
    void deterministic() {
        assertThat(new ScheduleGenerator().generate(clubs, 7L))
                .isEqualTo(new ScheduleGenerator().generate(clubs, 7L));
    }

    @Test
    @DisplayName("standings: 3 points per win, 1 per draw, tie-breakers")
    void standings() {
        List<Match> matches = List.of(
                new Match(1L, 1L, 1L, 2L, 2, 0, MatchStatus.FINISHED, 90, 0L),
                new Match(2L, 1L, 3L, 4L, 1, 1, MatchStatus.FINISHED, 90, 0L),
                new Match(3L, 2L, 2L, 3L, 0, 3, MatchStatus.FINISHED, 90, 0L),
                new Match(4L, 2L, 4L, 1L, 0, 0, MatchStatus.SCHEDULED, 0, 0L));
        List<StandingRow> rows = new StandingsCalculator().calculate(List.of(1L, 2L, 3L, 4L), matches);
        assertThat(rows.get(0).clubId()).isEqualTo(3L);
        assertThat(rows.get(0).points()).isEqualTo(4);
        assertThat(rows.get(1).clubId()).isEqualTo(1L);
        assertThat(rows.get(1).goalDifference()).isEqualTo(2);
        assertThat(rows.get(3).clubId()).isEqualTo(2L);
        assertThat(rows.get(3).losses()).isEqualTo(2);
    }
}
