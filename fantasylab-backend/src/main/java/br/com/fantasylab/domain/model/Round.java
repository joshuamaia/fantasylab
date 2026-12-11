package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.RoundStatus;

import java.time.Instant;

public class Round {

    private final Long id;
    private final Long championshipId;
    private final int number;
    private RoundStatus status;
    private Instant startedAt;
    private Instant finishedAt;
    private final Long version;

    public Round(Long id, Long championshipId, int number, RoundStatus status, Instant startedAt,
                 Instant finishedAt, Long version) {
        this.id = id;
        this.championshipId = championshipId;
        this.number = number;
        this.status = status;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.version = version;
    }

    public void open() { this.status = RoundStatus.OPEN; }

    public void start(Instant now) {
        this.status = RoundStatus.IN_PROGRESS;
        this.startedAt = now;
    }

    public void finish(Instant now) {
        this.status = RoundStatus.FINISHED;
        this.finishedAt = now;
    }

    public Long getId() { return id; }
    public Long getChampionshipId() { return championshipId; }
    public int getNumber() { return number; }
    public RoundStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public Long getVersion() { return version; }
}
