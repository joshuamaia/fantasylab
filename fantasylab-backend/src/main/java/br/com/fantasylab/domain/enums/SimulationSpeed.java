package br.com.fantasylab.domain.enums;

/**
 * Simulation speeds. A match lasts 90 simulated minutes; each tick advances
 * {@code minutesPerTick} minutes every {@code tickMillis} milliseconds.
 */
public enum SimulationSpeed {
    FAST(3, 500),      // 30 ticks x 0.5s  ~ 15 seconds
    NORMAL(1, 500),    // 90 ticks x 0.5s  ~ 45 seconds
    DETAILED(1, 1000), // 90 ticks x 1.0s  ~ 90 seconds
    INSTANT(90, 1);    // used internally by the demo data seeder

    private final int minutesPerTick;
    private final long tickMillis;

    SimulationSpeed(int minutesPerTick, long tickMillis) {
        this.minutesPerTick = minutesPerTick;
        this.tickMillis = tickMillis;
    }

    public int minutesPerTick() {
        return minutesPerTick;
    }

    public long tickMillis() {
        return tickMillis;
    }

    public long approximateSeconds() {
        return (long) Math.ceil(90.0 / minutesPerTick) * tickMillis / 1000;
    }
}
