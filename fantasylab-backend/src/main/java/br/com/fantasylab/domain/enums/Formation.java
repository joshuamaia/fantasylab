package br.com.fantasylab.domain.enums;

import java.util.EnumMap;
import java.util.Map;

/** Tactical formations and the number of players required per position. */
public enum Formation {
    F_4_3_3("4-3-3", 2, 2, 3, 3),
    F_4_4_2("4-4-2", 2, 2, 4, 2),
    F_3_5_2("3-5-2", 0, 3, 5, 2),
    F_3_4_3("3-4-3", 0, 3, 4, 3),
    F_5_3_2("5-3-2", 2, 3, 3, 2);

    public static final int STARTERS = 11;

    private final String label;
    private final Map<Position, Integer> slots = new EnumMap<>(Position.class);

    Formation(String label, int fullbacks, int defenders, int midfielders, int forwards) {
        this.label = label;
        slots.put(Position.GOALKEEPER, 1);
        slots.put(Position.FULLBACK, fullbacks);
        slots.put(Position.DEFENDER, defenders);
        slots.put(Position.MIDFIELDER, midfielders);
        slots.put(Position.FORWARD, forwards);
    }

    public String label() {
        return label;
    }

    public int slotsFor(Position position) {
        return slots.get(position);
    }

    public Map<Position, Integer> slots() {
        return Map.copyOf(slots);
    }

    public static Formation fromLabel(String value) {
        for (Formation f : values()) {
            if (f.label.equals(value) || f.name().equals(value)) {
                return f;
            }
        }
        throw new IllegalArgumentException("Unknown formation: " + value);
    }
}
