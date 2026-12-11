package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Position;

/**
 * Technical attributes (1..99) used by the match engine.
 *
 * @param involvement probability of taking part in plays
 */
public record PlayerAttributes(int attack, int defense, int creativity, int discipline,
                               int finishing, int goalkeeping, int involvement) {

    public PlayerAttributes {
        for (int v : new int[]{attack, defense, creativity, discipline, finishing, goalkeeping, involvement}) {
            if (v < 1 || v > 99) {
                throw new IllegalArgumentException("Attributes must be between 1 and 99");
            }
        }
    }

    /** Overall rating weighted by position. */
    public int overall(Position position) {
        double value = switch (position) {
            case GOALKEEPER -> goalkeeping * 0.7 + defense * 0.15 + discipline * 0.15;
            case FULLBACK -> defense * 0.4 + attack * 0.2 + creativity * 0.2 + involvement * 0.2;
            case DEFENDER -> defense * 0.6 + discipline * 0.15 + involvement * 0.15 + attack * 0.1;
            case MIDFIELDER -> creativity * 0.4 + attack * 0.2 + involvement * 0.2 + defense * 0.2;
            case FORWARD -> finishing * 0.45 + attack * 0.35 + creativity * 0.1 + involvement * 0.1;
        };
        return (int) Math.round(value);
    }
}
