package br.com.fantasylab.domain.enums;

public enum SimulationStatus {
    RUNNING, COMPLETED, INTERRUPTED, FAILED;

    public boolean isResumable() {
        return this == INTERRUPTED || this == FAILED;
    }
}
