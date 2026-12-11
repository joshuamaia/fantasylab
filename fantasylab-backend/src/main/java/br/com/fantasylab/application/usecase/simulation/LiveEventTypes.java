package br.com.fantasylab.application.usecase.simulation;

/** Types of real-time events sent through Server-Sent Events. */
public final class LiveEventTypes {
    public static final String ROUND_STARTED = "ROUND_STARTED";
    public static final String ROUND_PROGRESS = "ROUND_PROGRESS";
    public static final String MATCH_STARTED = "MATCH_STARTED";
    public static final String MATCH_EVENT = "MATCH_EVENT";
    public static final String MATCH_SCORE_UPDATED = "MATCH_SCORE_UPDATED";
    public static final String PLAYER_SCORE_UPDATED = "PLAYER_SCORE_UPDATED";
    public static final String TEAM_SCORE_UPDATED = "TEAM_SCORE_UPDATED";
    public static final String RANKING_UPDATED = "RANKING_UPDATED";
    public static final String MATCH_FINISHED = "MATCH_FINISHED";
    public static final String PLAYER_PRICE_UPDATED = "PLAYER_PRICE_UPDATED";
    public static final String ROUND_FINISHED = "ROUND_FINISHED";
    public static final String MARKET_STATUS_CHANGED = "MARKET_STATUS_CHANGED";
    public static final String SIMULATION_INTERRUPTED = "SIMULATION_INTERRUPTED";

    private LiveEventTypes() {
    }
}
