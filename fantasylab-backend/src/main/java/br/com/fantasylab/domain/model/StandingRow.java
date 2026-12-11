package br.com.fantasylab.domain.model;

public record StandingRow(int position, Long clubId, int played, int wins, int draws, int losses,
                          int goalsFor, int goalsAgainst, int points) {

    public int goalDifference() {
        return goalsFor - goalsAgainst;
    }
}
