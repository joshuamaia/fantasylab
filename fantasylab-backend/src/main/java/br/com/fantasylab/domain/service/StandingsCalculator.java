package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.model.Match;
import br.com.fantasylab.domain.model.StandingRow;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Club table: 3 points per win, 1 per draw. Tie-breakers: wins, goal difference, goals for. */
public class StandingsCalculator {

    public List<StandingRow> calculate(Collection<Long> clubIds, Collection<Match> matches) {
        Map<Long, int[]> table = new LinkedHashMap<>();
        clubIds.forEach(id -> table.put(id, new int[7]));
        for (Match m : matches) {
            if (m.getStatus() != MatchStatus.FINISHED) {
                continue;
            }
            int[] home = table.computeIfAbsent(m.getHomeClubId(), k -> new int[7]);
            int[] away = table.computeIfAbsent(m.getAwayClubId(), k -> new int[7]);
            register(home, m.getHomeScore(), m.getAwayScore());
            register(away, m.getAwayScore(), m.getHomeScore());
        }
        List<StandingRow> rows = new ArrayList<>();
        table.forEach((id, s) -> rows.add(new StandingRow(0, id, s[0], s[1], s[2], s[3], s[4], s[5], s[6])));
        rows.sort(Comparator.comparingInt(StandingRow::points).reversed()
                .thenComparing(Comparator.comparingInt(StandingRow::wins).reversed())
                .thenComparing(Comparator.comparingInt(StandingRow::goalDifference).reversed())
                .thenComparing(Comparator.comparingInt(StandingRow::goalsFor).reversed())
                .thenComparing(StandingRow::clubId));
        List<StandingRow> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StandingRow r = rows.get(i);
            result.add(new StandingRow(i + 1, r.clubId(), r.played(), r.wins(), r.draws(), r.losses(),
                    r.goalsFor(), r.goalsAgainst(), r.points()));
        }
        return result;
    }

    // [played, wins, draws, losses, goalsFor, goalsAgainst, points]
    private void register(int[] s, int scored, int conceded) {
        s[0]++;
        s[4] += scored;
        s[5] += conceded;
        if (scored > conceded) {
            s[1]++;
            s[6] += 3;
        } else if (scored == conceded) {
            s[2]++;
            s[6] += 1;
        } else {
            s[3]++;
        }
    }
}
