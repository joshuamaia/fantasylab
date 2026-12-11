package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.MatchStatus;

public class Match {

    private final Long id;
    private final Long roundId;
    private final Long homeClubId;
    private final Long awayClubId;
    private int homeScore;
    private int awayScore;
    private MatchStatus status;
    private int currentMinute;
    private final Long version;

    public Match(Long id, Long roundId, Long homeClubId, Long awayClubId, int homeScore, int awayScore,
                 MatchStatus status, int currentMinute, Long version) {
        this.id = id;
        this.roundId = roundId;
        this.homeClubId = homeClubId;
        this.awayClubId = awayClubId;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.status = status;
        this.currentMinute = currentMinute;
        this.version = version;
    }

    public void start() {
        this.status = MatchStatus.LIVE;
        this.currentMinute = 0;
        this.homeScore = 0;
        this.awayScore = 0;
    }

    public void update(int minute, int home, int away) {
        this.currentMinute = minute;
        this.homeScore = home;
        this.awayScore = away;
    }

    public void finish() {
        this.status = MatchStatus.FINISHED;
        this.currentMinute = 90;
    }

    public boolean involves(Long clubId) {
        return homeClubId.equals(clubId) || awayClubId.equals(clubId);
    }

    public Long getId() { return id; }
    public Long getRoundId() { return roundId; }
    public Long getHomeClubId() { return homeClubId; }
    public Long getAwayClubId() { return awayClubId; }
    public int getHomeScore() { return homeScore; }
    public int getAwayScore() { return awayScore; }
    public MatchStatus getStatus() { return status; }
    public int getCurrentMinute() { return currentMinute; }
    public Long getVersion() { return version; }
}
