package br.com.fantasylab.domain.enums;

/** Playing positions supported by FantasyLab. */
public enum Position {
    GOALKEEPER, FULLBACK, DEFENDER, MIDFIELDER, FORWARD;

    public boolean isDefensive() {
        return this == GOALKEEPER || this == FULLBACK || this == DEFENDER;
    }
}
