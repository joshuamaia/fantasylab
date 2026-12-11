package br.com.fantasylab.domain.enums;

public enum PlayerStatus {
    AVAILABLE, DOUBTFUL, INJURED, SUSPENDED;

    public boolean canBeHired() {
        return this == AVAILABLE;
    }

    public boolean canPlay() {
        return this == AVAILABLE || this == DOUBTFUL;
    }
}
