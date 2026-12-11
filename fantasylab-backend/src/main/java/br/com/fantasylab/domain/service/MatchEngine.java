package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.ToDoubleFunction;

/**
 * Fictional match engine. Events are generated minute by minute, weighted by player
 * attributes and positions (forwards score more, midfielders assist more, defenders tackle
 * more, goalkeepers save). Every generated event is immediately applied to the
 * {@link MatchState}, keeping the match consistent: assists always follow a goal, sent-off
 * or substituted players produce no further events and the score equals the goals.
 */
public class MatchEngine {

    static final double CHANCE_PROBABILITY = 0.08;
    static final double PENALTY_PROBABILITY = 0.0025;
    static final double TACKLE_PROBABILITY = 0.22;
    static final double FOUL_PROBABILITY = 0.13;
    static final double OWN_GOAL_PROBABILITY = 0.0007;
    static final double SUBSTITUTION_PROBABILITY = 0.12;
    static final double HOME_ADVANTAGE = 1.08;

    /** Simulates one minute for both clubs and returns the generated events, already applied. */
    public List<SimEvent> simulateMinute(MatchState state, int minute, SplittableRandom rng) {
        List<SimEvent> events = new ArrayList<>();
        state.advanceTo(minute);
        for (Long clubId : List.of(state.homeClubId(), state.awayClubId())) {
            Long opponent = state.opponentOf(clubId);
            double homeFactor = clubId.equals(state.homeClubId()) ? HOME_ADVANTAGE : 1.0;
            if (minute >= 60 && minute <= 85 && rng.nextDouble() < SUBSTITUTION_PROBABILITY) {
                substitution(state, clubId, minute, rng, events);
            }
            if (rng.nextDouble() < CHANCE_PROBABILITY * homeFactor * strengthRatio(state, clubId, opponent)) {
                chance(state, clubId, opponent, minute, rng, events);
            }
            if (rng.nextDouble() < PENALTY_PROBABILITY) {
                penalty(state, clubId, opponent, minute, rng, events);
            }
            if (rng.nextDouble() < TACKLE_PROBABILITY) {
                Player tackler = pick(outfield(state, clubId), rng, p -> tackleWeight(p));
                if (tackler != null) {
                    emit(state, events, minute, EventType.TACKLE, tackler.getId(), clubId, null);
                }
            }
            if (rng.nextDouble() < FOUL_PROBABILITY) {
                foul(state, clubId, minute, rng, events);
            }
            if (rng.nextDouble() < OWN_GOAL_PROBABILITY) {
                Player defender = pick(defenders(state, clubId), rng, p -> 1.0);
                if (defender != null) {
                    emit(state, events, minute, EventType.OWN_GOAL, defender.getId(), clubId, null);
                    concede(state, clubId, minute, events);
                }
            }
        }
        return events;
    }

    /** Final events, generated only after the match ends: clean sheets. */
    public List<SimEvent> finish(MatchState state) {
        List<SimEvent> events = new ArrayList<>();
        int minute = 90;
        state.advanceTo(minute);
        for (Long clubId : List.of(state.homeClubId(), state.awayClubId())) {
            if (state.goals(state.opponentOf(clubId)) > 0) {
                continue;
            }
            for (MatchState.Participation p : List.copyOf(state.participations())) {
                if (p.clubId().equals(clubId) && p.player().getPosition().isDefensive()
                        && p.minutesPlayed(minute) >= 60) {
                    emit(state, events, minute, EventType.CLEAN_SHEET, p.player().getId(), clubId, null);
                }
            }
        }
        return events;
    }

    private void chance(MatchState state, Long clubId, Long opponent, int minute, SplittableRandom rng,
                        List<SimEvent> events) {
        Player shooter = pick(outfield(state, clubId), rng, this::shotWeight);
        if (shooter == null) {
            return;
        }
        PlayerAttributes a = shooter.getAttributes();
        Player keeper = state.goalkeeperOnPitch(opponent);
        double onTarget = 0.35 + a.finishing() / 250.0;
        if (rng.nextDouble() < onTarget) {
            int keeperSkill = keeper == null ? 20 : keeper.getAttributes().goalkeeping();
            double goal = clamp(0.30 + (a.finishing() - keeperSkill) / 300.0, 0.12, 0.60);
            if (rng.nextDouble() < goal) {
                emit(state, events, minute, EventType.GOAL, shooter.getId(), clubId, null);
                if (rng.nextDouble() < 0.72) {
                    List<Player> mates = state.onPitch(clubId).stream()
                            .filter(p -> !p.getId().equals(shooter.getId())).toList();
                    Player assistant = pick(mates, rng, this::assistWeight);
                    if (assistant != null) {
                        emit(state, events, minute, EventType.ASSIST, assistant.getId(), clubId, shooter.getId());
                    }
                }
                concede(state, opponent, minute, events);
            } else {
                emit(state, events, minute, EventType.SHOT_SAVED, shooter.getId(), clubId, null);
                if (keeper != null) {
                    emit(state, events, minute, EventType.GOALKEEPER_SAVE, keeper.getId(), opponent, shooter.getId());
                }
            }
        } else if (rng.nextDouble() < 0.12) {
            emit(state, events, minute, EventType.SHOT_POST, shooter.getId(), clubId, null);
        }
    }

    private void penalty(MatchState state, Long clubId, Long opponent, int minute, SplittableRandom rng,
                         List<SimEvent> events) {
        Player taker = outfield(state, clubId).stream()
                .max((x, y) -> Integer.compare(x.getAttributes().finishing(), y.getAttributes().finishing()))
                .orElse(null);
        if (taker == null) {
            return;
        }
        Player keeper = state.goalkeeperOnPitch(opponent);
        double roll = rng.nextDouble();
        double saveChance = keeper == null ? 0 : 0.10 + keeper.getAttributes().goalkeeping() / 1000.0;
        if (roll < 0.74) {
            emit(state, events, minute, EventType.GOAL, taker.getId(), clubId, null);
            concede(state, opponent, minute, events);
        } else if (roll < 0.74 + saveChance) {
            emit(state, events, minute, EventType.PENALTY_MISSED, taker.getId(), clubId, null);
            emit(state, events, minute, EventType.PENALTY_SAVE, keeper.getId(), opponent, taker.getId());
        } else {
            emit(state, events, minute, EventType.PENALTY_MISSED, taker.getId(), clubId, null);
        }
    }

    private void foul(MatchState state, Long clubId, int minute, SplittableRandom rng, List<SimEvent> events) {
        Player fouler = pick(state.onPitch(clubId), rng, this::foulWeight);
        if (fouler == null) {
            return;
        }
        emit(state, events, minute, EventType.FOUL, fouler.getId(), clubId, null);
        int discipline = fouler.getAttributes().discipline();
        double yellow = 0.10 + (100 - discipline) / 600.0;
        double roll = rng.nextDouble();
        if (roll < 0.012) {
            sendOff(state, fouler, clubId, minute, rng, events);
        } else if (roll < 0.012 + yellow) {
            emit(state, events, minute, EventType.YELLOW_CARD, fouler.getId(), clubId, null);
            if (state.participation(fouler.getId()).yellowCards() >= 2) {
                sendOff(state, fouler, clubId, minute, rng, events);
            }
        }
    }

    private void sendOff(MatchState state, Player player, Long clubId, int minute, SplittableRandom rng,
                         List<SimEvent> events) {
        emit(state, events, minute, EventType.RED_CARD, player.getId(), clubId, null);
        if (player.getPosition() == Position.GOALKEEPER
                && state.substitutionsUsed(clubId) < MatchState.MAX_SUBSTITUTIONS) {
            Player reserveKeeper = state.bench(clubId).stream()
                    .filter(p -> p.getPosition() == Position.GOALKEEPER).findFirst().orElse(null);
            Player out = pick(outfield(state, clubId), rng, p -> 100.0 - p.overall());
            if (reserveKeeper != null && out != null) {
                emit(state, events, minute, EventType.SUBSTITUTION, reserveKeeper.getId(), clubId, out.getId());
            }
        }
    }

    private void substitution(MatchState state, Long clubId, int minute, SplittableRandom rng, List<SimEvent> events) {
        if (state.substitutionsUsed(clubId) >= MatchState.MAX_SUBSTITUTIONS) {
            return;
        }
        Player out = pick(outfield(state, clubId), rng, p -> 1.0 + Math.max(0, 90 - p.overall()));
        if (out == null) {
            return;
        }
        List<Player> candidates = state.bench(clubId).stream()
                .filter(p -> p.getPosition() != Position.GOALKEEPER).toList();
        List<Player> samePosition = candidates.stream().filter(p -> p.getPosition() == out.getPosition()).toList();
        Player in = pick(samePosition.isEmpty() ? candidates : samePosition, rng, p -> (double) p.overall());
        if (in != null) {
            emit(state, events, minute, EventType.SUBSTITUTION, in.getId(), clubId, out.getId());
        }
    }

    private void concede(MatchState state, Long clubId, int minute, List<SimEvent> events) {
        Player keeper = state.goalkeeperOnPitch(clubId);
        if (keeper != null) {
            emit(state, events, minute, EventType.GOAL_CONCEDED, keeper.getId(), clubId, null);
        }
    }

    private void emit(MatchState state, List<SimEvent> events, int minute, EventType type, Long playerId,
                      Long clubId, Long related) {
        SimEvent event = new SimEvent(state.nextSequence(), minute, type, playerId, clubId, related);
        state.apply(event);
        events.add(event);
    }

    private double strengthRatio(MatchState state, Long clubId, Long opponent) {
        double attack = state.onPitch(clubId).stream()
                .mapToDouble(p -> (p.getAttributes().attack() + p.getAttributes().creativity()) / 2.0).sum();
        double defense = state.onPitch(opponent).stream()
                .mapToDouble(p -> p.getAttributes().defense()).sum();
        return clamp(attack / Math.max(1, defense), 0.6, 1.6);
    }

    private List<Player> outfield(MatchState state, Long clubId) {
        return state.onPitch(clubId).stream().filter(p -> p.getPosition() != Position.GOALKEEPER).toList();
    }

    private List<Player> defenders(MatchState state, Long clubId) {
        return state.onPitch(clubId).stream()
                .filter(p -> p.getPosition() == Position.DEFENDER || p.getPosition() == Position.FULLBACK).toList();
    }

    double shotWeight(Player p) {
        double base = switch (p.getPosition()) {
            case FORWARD -> 6.0;
            case MIDFIELDER -> 2.5;
            case FULLBACK -> 0.8;
            case DEFENDER -> 0.7;
            case GOALKEEPER -> 0.0;
        };
        PlayerAttributes a = p.getAttributes();
        return base * (a.finishing() + a.attack()) / 2.0 * a.involvement() / 50.0;
    }

    double assistWeight(Player p) {
        double base = switch (p.getPosition()) {
            case MIDFIELDER -> 5.0;
            case FORWARD -> 2.5;
            case FULLBACK -> 2.2;
            case DEFENDER -> 0.6;
            case GOALKEEPER -> 0.05;
        };
        PlayerAttributes a = p.getAttributes();
        return base * a.creativity() * a.involvement() / 50.0;
    }

    double tackleWeight(Player p) {
        double base = switch (p.getPosition()) {
            case DEFENDER -> 4.0;
            case FULLBACK -> 3.5;
            case MIDFIELDER -> 2.2;
            case FORWARD -> 0.4;
            case GOALKEEPER -> 0.0;
        };
        PlayerAttributes a = p.getAttributes();
        return base * a.defense() * a.involvement() / 50.0;
    }

    double foulWeight(Player p) {
        double base = switch (p.getPosition()) {
            case DEFENDER -> 3.0;
            case FULLBACK, MIDFIELDER -> 2.5;
            case FORWARD -> 1.5;
            case GOALKEEPER -> 0.2;
        };
        return base * (110 - p.getAttributes().discipline());
    }

    private Player pick(List<Player> players, SplittableRandom rng, ToDoubleFunction<Player> weight) {
        double total = 0;
        for (Player p : players) {
            total += Math.max(0, weight.applyAsDouble(p));
        }
        if (total <= 0) {
            return null;
        }
        double roll = rng.nextDouble() * total;
        for (Player p : players) {
            roll -= Math.max(0, weight.applyAsDouble(p));
            if (roll <= 0) {
                return p;
            }
        }
        return players.getLast();
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
