package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;

import java.time.Instant;

/** Persistent progress of a round simulation; enables safe resumption. */
public class SimulationExecution {

    public static final int FINAL_MINUTE = 90;

    private final Long id;
    private final Long roundId;
    private SimulationStatus status;
    private SimulationSpeed speed;
    private int currentMinute;
    private final Instant startedAt;
    private Instant finishedAt;
    private Instant lastProgressAt;
    private String errorMessage;
    private int attempts;
    private final String startedBy;
    private final Long version;

    public SimulationExecution(Long id, Long roundId, SimulationStatus status, SimulationSpeed speed, int currentMinute,
                               Instant startedAt, Instant finishedAt, Instant lastProgressAt, String errorMessage,
                               int attempts, String startedBy, Long version) {
        this.id = id;
        this.roundId = roundId;
        this.status = status;
        this.speed = speed;
        this.currentMinute = currentMinute;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.lastProgressAt = lastProgressAt;
        this.errorMessage = errorMessage;
        this.attempts = attempts;
        this.startedBy = startedBy;
        this.version = version;
    }

    public static SimulationExecution start(Long roundId, SimulationSpeed speed, String startedBy, Instant now) {
        return new SimulationExecution(null, roundId, SimulationStatus.RUNNING, speed, 0, now, null, now, null, 1,
                startedBy, null);
    }

    public int nextMinute() {
        return Math.min(FINAL_MINUTE, currentMinute + speed.minutesPerTick());
    }

    public boolean allMinutesPlayed() {
        return currentMinute >= FINAL_MINUTE;
    }

    public void progress(int minute, Instant now) {
        this.currentMinute = minute;
        this.lastProgressAt = now;
    }

    public void complete(Instant now) {
        this.status = SimulationStatus.COMPLETED;
        this.finishedAt = now;
        this.lastProgressAt = now;
        this.errorMessage = null;
    }

    public void interrupt(String reason) {
        this.status = SimulationStatus.INTERRUPTED;
        this.errorMessage = reason;
    }

    public void fail(String reason) {
        this.status = SimulationStatus.FAILED;
        this.errorMessage = reason;
    }

    public void resume(SimulationSpeed newSpeed, Instant now) {
        this.status = SimulationStatus.RUNNING;
        if (newSpeed != null) {
            this.speed = newSpeed;
        }
        this.attempts++;
        this.lastProgressAt = now;
        this.errorMessage = null;
    }

    public int progressPercent() {
        if (status == SimulationStatus.COMPLETED) {
            return 100;
        }
        return Math.min(99, currentMinute * 100 / FINAL_MINUTE);
    }

    public Long getId() { return id; }
    public Long getRoundId() { return roundId; }
    public SimulationStatus getStatus() { return status; }
    public SimulationSpeed getSpeed() { return speed; }
    public int getCurrentMinute() { return currentMinute; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public Instant getLastProgressAt() { return lastProgressAt; }
    public String getErrorMessage() { return errorMessage; }
    public int getAttempts() { return attempts; }
    public String getStartedBy() { return startedBy; }
    public Long getVersion() { return version; }
}
