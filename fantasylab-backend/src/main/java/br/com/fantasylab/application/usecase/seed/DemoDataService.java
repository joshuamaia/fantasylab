package br.com.fantasylab.application.usecase.seed;

import br.com.fantasylab.application.usecase.LineupService;
import br.com.fantasylab.application.usecase.MarketService;
import br.com.fantasylab.application.usecase.simulation.SimulationService;
import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.SimulationExecution;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.SimulationTickUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.PlayerRepositoryPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import br.com.fantasylab.domain.service.SeededRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * Populates the database with deterministic demo data: base data, participants' lineups
 * (built through the real market rules) and three rounds simulated with the real engine,
 * leaving round 4 open for a live simulation. Idempotent: nothing happens if data exists.
 */
@Service
public class DemoDataService {

    public static final long SEED = 20260611L;
    public static final int FINISHED_ROUNDS = 3;

    private static final Logger log = LoggerFactory.getLogger(DemoDataService.class);
    private static final BigDecimal RESERVE_PER_SLOT = new BigDecimal("4.50");

    private final DemoBaseDataWriter baseDataWriter;
    private final UserRepositoryPort users;
    private final PlayerRepositoryPort players;
    private final MarketService market;
    private final LineupService lineupService;
    private final SimulationService simulationService;
    private final SimulationTickUseCase ticks;

    public DemoDataService(DemoBaseDataWriter baseDataWriter, UserRepositoryPort users, PlayerRepositoryPort players,
                           MarketService market, LineupService lineupService, SimulationService simulationService,
                           SimulationTickUseCase ticks) {
        this.baseDataWriter = baseDataWriter;
        this.users = users;
        this.players = players;
        this.market = market;
        this.lineupService = lineupService;
        this.simulationService = simulationService;
        this.ticks = ticks;
    }

    public boolean seedIfEmpty() {
        if (!baseDataWriter.writeIfEmpty(SEED)) {
            log.info("Demo data already present; seeding skipped");
            return false;
        }
        long start = System.currentTimeMillis();
        List<User> participants = users.findAll().stream().sorted(Comparator.comparing(User::id)).toList();
        for (int round = 1; round <= FINISHED_ROUNDS; round++) {
            manageTeams(participants, round);
            SimulationExecution execution = simulationService.startRound(SimulationSpeed.INSTANT, "seed");
            int guard = 0;
            while (ticks.advance(execution.getId()) == SimulationTickUseCase.TickResult.CONTINUE && guard++ < 200) {
                // the INSTANT speed plays 90 minutes per tick
            }
        }
        manageTeams(participants, FINISHED_ROUNDS + 1);
        log.info("Demo data created in {} ms", System.currentTimeMillis() - start);
        return true;
    }

    private void manageTeams(List<User> participants, int round) {
        for (User user : participants) {
            SplittableRandom rng = SeededRandom.of(SEED, round, user.id(), 5);
            try {
                manageTeam(user.id(), round, rng);
            } catch (BusinessException e) {
                log.warn("Demo team of {} could not be completed in round {}: {}", user.username(), round,
                        e.getMessage());
            }
        }
    }

    private void manageTeam(Long userId, int round, SplittableRandom rng) {
        Views.LineupView lineup = lineupService.current(userId);
        if (lineup.players().isEmpty()) {
            Formation[] formations = Formation.values();
            lineupService.changeFormation(userId, formations[rng.nextInt(formations.length)]);
        } else {
            // sell unavailable players and, from round 2 on, one or two random players
            List<Views.LineupPlayerView> current = new ArrayList<>(lineup.players());
            for (Views.LineupPlayerView p : current) {
                if (p.player().status() == PlayerStatus.INJURED || p.player().status() == PlayerStatus.SUSPENDED) {
                    market.sell(userId, p.player().id());
                }
            }
            int changes = 1 + rng.nextInt(2);
            for (int i = 0; i < changes; i++) {
                List<Views.LineupPlayerView> remaining = lineupService.current(userId).players();
                if (!remaining.isEmpty()) {
                    market.sell(userId, remaining.get(rng.nextInt(remaining.size())).player().id());
                }
            }
        }
        fill(userId, rng);
        Views.LineupView filled = lineupService.current(userId);
        filled.players().stream()
                .max(Comparator.comparing((Views.LineupPlayerView p) -> p.player().averageScore())
                        .thenComparing(p -> p.player().price()))
                .ifPresent(best -> lineupService.chooseCaptain(userId, best.player().id()));
        lineupService.confirm(userId);
    }

    /** Buys players for every open slot, spreading the budget over the remaining slots. */
    private void fill(Long userId, SplittableRandom rng) {
        List<Player> available = players.findAll().stream()
                .filter(p -> p.getStatus() == PlayerStatus.AVAILABLE)
                .sorted(Comparator.comparing(Player::getId)).toList();
        Map<Long, Double> noise = new java.util.HashMap<>();
        available.forEach(p -> noise.put(p.getId(), p.overall() + rng.nextDouble() * 12));
        Views.LineupView lineup = lineupService.current(userId);
        Set<Long> owned = new HashSet<>(lineup.players().stream().map(p -> p.player().id()).toList());
        for (Position position : Position.values()) {
            int missing = -lineup.adjustments().getOrDefault(position, 0);
            for (int i = 0; i < missing; i++) {
                Views.LineupView currentLineup = lineupService.current(userId);
                int openSlots = 11 - currentLineup.players().size();
                BigDecimal cheapest = available.stream().filter(p -> !owned.contains(p.getId()))
                        .map(Player::getPrice).min(BigDecimal::compareTo).orElse(RESERVE_PER_SLOT);
                BigDecimal reservePerSlot = cheapest.max(RESERVE_PER_SLOT);
                BigDecimal cap = currentLineup.balance()
                        .subtract(reservePerSlot.multiply(BigDecimal.valueOf(Math.max(0, openSlots - 1))));
                List<Player> candidates = available.stream()
                        .filter(p -> p.getPosition() == position && !owned.contains(p.getId()))
                        .filter(p -> p.getPrice().compareTo(cap) <= 0)
                        .sorted(Comparator.comparing((Player p) -> noise.get(p.getId())).reversed())
                        .limit(6).toList();
                if (candidates.isEmpty()) {
                    candidates = available.stream()
                            .filter(p -> p.getPosition() == position && !owned.contains(p.getId()))
                            .sorted(Comparator.comparing(Player::getPrice)).limit(1).toList();
                }
                Player chosen = candidates.get(rng.nextInt(candidates.size()));
                try {
                    market.buy(userId, chosen.getId());
                } catch (BusinessException e) {
                    // fall back to the cheapest player of the position
                    chosen = available.stream()
                            .filter(p -> p.getPosition() == position && !owned.contains(p.getId()))
                            .min(Comparator.comparing(Player::getPrice)).orElseThrow(() -> e);
                    market.buy(userId, chosen.getId());
                }
                owned.add(chosen.getId());
            }
        }
    }

    public Map<String, Object> describe() {
        return Map.of("seed", SEED, "finishedRounds", FINISHED_ROUNDS);
    }
}
