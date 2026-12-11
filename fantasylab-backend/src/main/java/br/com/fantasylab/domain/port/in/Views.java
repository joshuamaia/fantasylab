package br.com.fantasylab.domain.port.in;

import br.com.fantasylab.domain.enums.EventType;
import br.com.fantasylab.domain.enums.LineupStatus;
import br.com.fantasylab.domain.enums.MatchStatus;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.enums.Role;
import br.com.fantasylab.domain.enums.RoundStatus;
import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;
import br.com.fantasylab.domain.enums.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Output models of the inbound ports. They are immutable views, never persistence entities.
 */
public final class Views {

    private Views() {
    }

    public record CurrentUserView(Long id, String username, String displayName, Role role, Long teamId,
                                  String teamName) {
    }

    public record AuthView(String token, String tokenType, long expiresIn, CurrentUserView user) {
    }

    public record ClubView(Long id, String name, String shortName, String city, String primaryColor,
                           String secondaryColor, String crestPattern) {
    }

    public record PlayerView(Long id, String name, ClubView club, Position position, int age, int shirtNumber,
                             BigDecimal price, BigDecimal previousPrice, BigDecimal variation,
                             BigDecimal averageScore, BigDecimal lastScore, BigDecimal totalScore, int gamesPlayed,
                             PlayerStatus status, int avatarSeed, boolean inMyLineup) {
    }

    public record AttributesView(int attack, int defense, int creativity, int discipline, int finishing,
                                 int goalkeeping, int involvement, int overall) {
    }

    public record PricePointView(int roundNumber, BigDecimal oldPrice, BigDecimal newPrice, BigDecimal variation,
                                 BigDecimal roundPoints) {
    }

    public record PlayerRoundScoreView(int roundNumber, Long matchId, BigDecimal points, int minutesPlayed,
                                       int goals, int assists, int saves, int yellowCards, int redCards) {
    }

    public record PlayerDetailView(PlayerView player, AttributesView attributes, List<PricePointView> priceHistory,
                                   List<PlayerRoundScoreView> scores) {
    }

    public record PageView<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    public record LineupPlayerView(PlayerView player, BigDecimal livePoints, boolean captain) {
    }

    public record LineupView(Long teamId, String teamName, String formation, Long captainId, LineupStatus status,
                             BigDecimal balance, BigDecimal teamValue, BigDecimal patrimony, boolean marketOpen,
                             int roundNumber, RoundStatus roundStatus, List<LineupPlayerView> players,
                             Map<Position, Integer> slots, Map<Position, Integer> adjustments, boolean complete,
                             List<String> issues, BigDecimal liveRoundPoints) {
    }

    public record FormationView(String code, String label, Map<Position, Integer> slots) {
    }

    public record MarketStatusView(boolean marketOpen, int currentRound, int totalRounds, RoundStatus roundStatus,
                                   boolean simulationRunning) {
    }

    public record TransactionView(Long id, Long playerId, String playerName, TransactionType type, BigDecimal price,
                                  BigDecimal balanceAfter, Integer roundNumber, Instant createdAt) {
    }

    public record TeamView(Long id, String name, String ownerName, BigDecimal balance, BigDecimal totalPoints,
                           BigDecimal lastRoundPoints, BigDecimal patrimony) {
    }

    public record MatchView(Long id, int roundNumber, ClubView home, ClubView away, int homeScore, int awayScore,
                            MatchStatus status, int minute) {
    }

    public record EventView(Long id, Long matchId, int sequence, int minute, EventType type, Long playerId,
                            String playerName, Long clubId, String clubShortName, Long relatedPlayerId,
                            String relatedPlayerName, int roundNumber) {
    }

    public record MatchDetailView(MatchView match, List<EventView> events, List<PlayerRoundScoreLine> playerScores) {
    }

    public record PlayerRoundScoreLine(Long playerId, String playerName, Long clubId, Position position,
                                       BigDecimal points, int minutesPlayed, int goals, int assists) {
    }

    public record RoundView(Long id, int number, RoundStatus status, Instant startedAt, Instant finishedAt,
                            List<MatchView> matches) {
    }

    public record ChampionshipView(Long id, String name, int season, int totalRounds, int currentRound,
                                   boolean marketOpen, RoundStatus currentRoundStatus, int finishedRounds) {
    }

    public record StandingView(int position, ClubView club, int played, int wins, int draws, int losses,
                               int goalsFor, int goalsAgainst, int goalDifference, int points, List<String> form) {
    }

    public record RankingRowView(int position, Long teamId, String teamName, String ownerName,
                                 BigDecimal roundPoints, BigDecimal totalPoints, BigDecimal patrimony,
                                 Integer positionChange, boolean me) {
    }

    public record RankingView(String type, Integer roundNumber, boolean live, List<RankingRowView> rows) {
    }

    public record ChartPointView(int roundNumber, BigDecimal value) {
    }

    public record DashboardView(Long teamId, String teamName, String ownerName, BigDecimal patrimony,
                                BigDecimal balance, BigDecimal lastRoundPoints, BigDecimal totalPoints,
                                Integer rankingPosition, int participants, boolean marketOpen, int nextRound,
                                RoundStatus nextRoundStatus, int totalRounds, List<PlayerView> topValued,
                                List<PlayerView> topScorers, List<ChartPointView> patrimonyEvolution,
                                List<ChartPointView> scoreEvolution, LineupView lineup, List<MatchView> nextMatches) {
    }

    public record SnapshotPlayerView(Long playerId, String playerName, ClubView club, Position position,
                                     BigDecimal price, BigDecimal points, boolean captain, int avatarSeed) {
    }

    public record LineupHistoryView(int roundNumber, String formation, Long captainId, BigDecimal teamValue,
                                    BigDecimal points, Integer rankingPosition, List<SnapshotPlayerView> players) {
    }

    public record TeamRoundHistoryView(int roundNumber, BigDecimal points, BigDecimal totalPoints,
                                       Integer position, BigDecimal patrimony) {
    }

    public record ScoringRuleView(EventType eventType, BigDecimal points) {
    }

    public record LiveMatchView(MatchView match, List<EventView> recentEvents) {
    }

    public record LiveStateView(Long executionId, Long roundId, int roundNumber, RoundStatus roundStatus,
                                SimulationStatus status, SimulationSpeed speed, int minute, int progress,
                                List<MatchView> matches, List<EventView> feed, BigDecimal myTeamPoints,
                                List<LineupPlayerView> myPlayers, RankingView ranking, Instant serverTime) {
    }

    public record ExecutionView(Long id, Long roundId, int roundNumber, SimulationStatus status,
                                SimulationSpeed speed, int minute, int progress, Instant startedAt,
                                Instant finishedAt, Instant lastProgressAt, String errorMessage, int attempts,
                                String startedBy, long eventCount) {
    }

    public record SimulationErrorView(Long id, Long executionId, Integer roundNumber, String message,
                                      Instant occurredAt) {
    }

    public record AdminOverviewView(ChampionshipView championship, ExecutionView activeExecution,
                                    List<ExecutionView> executions, long users, long teams, long clubs,
                                    long players, long events, boolean resetAllowed,
                                    List<SimulationSpeedView> speeds) {
    }

    public record SimulationSpeedView(SimulationSpeed speed, long approximateSeconds) {
    }
}
