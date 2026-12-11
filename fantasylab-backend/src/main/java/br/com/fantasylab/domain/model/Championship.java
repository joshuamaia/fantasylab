package br.com.fantasylab.domain.model;

/** Round-robin championship (pontos corridos). Holds the market state. */
public class Championship {

    private final Long id;
    private final String name;
    private final int season;
    private final int totalRounds;
    private int currentRound;
    private boolean marketOpen;
    private final long seed;
    private final Long version;

    public Championship(Long id, String name, int season, int totalRounds, int currentRound,
                        boolean marketOpen, long seed, Long version) {
        this.id = id;
        this.name = name;
        this.season = season;
        this.totalRounds = totalRounds;
        this.currentRound = currentRound;
        this.marketOpen = marketOpen;
        this.seed = seed;
        this.version = version;
    }

    public void openMarket() { this.marketOpen = true; }

    public void closeMarket() { this.marketOpen = false; }

    public boolean hasNextRound() { return currentRound < totalRounds; }

    public void advanceRound() {
        if (hasNextRound()) {
            currentRound++;
        }
    }

    public boolean isFinished(boolean currentRoundFinished) {
        return currentRound == totalRounds && currentRoundFinished;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getSeason() { return season; }
    public int getTotalRounds() { return totalRounds; }
    public int getCurrentRound() { return currentRound; }
    public boolean isMarketOpen() { return marketOpen; }
    public long getSeed() { return seed; }
    public Long getVersion() { return version; }
}
