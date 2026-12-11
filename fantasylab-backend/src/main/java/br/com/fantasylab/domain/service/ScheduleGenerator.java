package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.Fixture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Double round-robin schedule (circle method). With N clubs it produces 2*(N-1) rounds,
 * N/2 matches per round, every club playing exactly once per round, and the second
 * half mirrors the first with home and away swapped.
 */
public class ScheduleGenerator {

    public List<Fixture> generate(List<Long> clubIds, long seed) {
        if (clubIds.size() % 2 != 0) {
            throw new IllegalArgumentException("An even number of clubs is required");
        }
        List<Long> clubs = new ArrayList<>(clubIds);
        Collections.shuffle(clubs, new Random(seed));
        int n = clubs.size();
        int roundsPerTurn = n - 1;
        List<Fixture> fixtures = new ArrayList<>();
        List<Long> rotation = new ArrayList<>(clubs.subList(1, n));
        for (int r = 0; r < roundsPerTurn; r++) {
            List<Long> current = new ArrayList<>();
            current.add(clubs.get(0));
            current.addAll(rotation);
            for (int i = 0; i < n / 2; i++) {
                Long a = current.get(i);
                Long b = current.get(n - 1 - i);
                boolean swap = (i == 0) ? r % 2 == 1 : (r + i) % 2 == 1;
                Long home = swap ? b : a;
                Long away = swap ? a : b;
                fixtures.add(new Fixture(r + 1, home, away));
                fixtures.add(new Fixture(r + 1 + roundsPerTurn, away, home));
            }
            Collections.rotate(rotation, 1);
        }
        fixtures.sort((x, y) -> Integer.compare(x.round(), y.round()));
        return fixtures;
    }
}
