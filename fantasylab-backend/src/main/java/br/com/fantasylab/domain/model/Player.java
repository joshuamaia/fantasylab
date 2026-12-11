package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A fictional football player available in the market. */
public class Player {

    private final Long id;
    private final Long clubId;
    private final String name;
    private final Position position;
    private final int age;
    private final int shirtNumber;
    private BigDecimal price;
    private BigDecimal previousPrice;
    private BigDecimal averageScore;
    private BigDecimal lastScore;
    private BigDecimal totalScore;
    private int gamesPlayed;
    private PlayerStatus status;
    private int statusRounds;
    private final int avatarSeed;
    private final PlayerAttributes attributes;
    private final Long version;

    public Player(Long id, Long clubId, String name, Position position, int age, int shirtNumber,
                  BigDecimal price, BigDecimal previousPrice, BigDecimal averageScore, BigDecimal lastScore,
                  BigDecimal totalScore, int gamesPlayed, PlayerStatus status, int statusRounds, int avatarSeed,
                  PlayerAttributes attributes, Long version) {
        this.id = id;
        this.clubId = clubId;
        this.name = name;
        this.position = position;
        this.age = age;
        this.shirtNumber = shirtNumber;
        this.price = Money.scale(price);
        this.previousPrice = Money.scale(previousPrice);
        this.averageScore = Money.scale(averageScore);
        this.lastScore = Money.scale(lastScore);
        this.totalScore = Money.scale(totalScore);
        this.gamesPlayed = gamesPlayed;
        this.status = status;
        this.statusRounds = statusRounds;
        this.avatarSeed = avatarSeed;
        this.attributes = attributes;
        this.version = version;
    }

    /** Applies the result of a round in which the player took part. */
    public void applyRoundPerformance(BigDecimal roundPoints, BigDecimal newPrice) {
        this.previousPrice = this.price;
        this.price = Money.scale(newPrice);
        this.lastScore = Money.scale(roundPoints);
        this.totalScore = Money.scale(this.totalScore.add(roundPoints));
        this.gamesPlayed++;
        this.averageScore = this.totalScore.divide(BigDecimal.valueOf(gamesPlayed), Money.SCALE, RoundingMode.HALF_UP);
    }

    /** Players that did not play keep their price; the variation indicator becomes stable. */
    public void applyRoundAbsence() {
        this.previousPrice = this.price;
        this.lastScore = Money.ZERO;
    }

    public void changeStatus(PlayerStatus newStatus, int rounds) {
        this.status = newStatus;
        this.statusRounds = Math.max(0, rounds);
    }

    public BigDecimal priceVariation() {
        return price.subtract(previousPrice);
    }

    public int overall() {
        return attributes.overall(position);
    }

    public Long getId() { return id; }
    public Long getClubId() { return clubId; }
    public String getName() { return name; }
    public Position getPosition() { return position; }
    public int getAge() { return age; }
    public int getShirtNumber() { return shirtNumber; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getPreviousPrice() { return previousPrice; }
    public BigDecimal getAverageScore() { return averageScore; }
    public BigDecimal getLastScore() { return lastScore; }
    public BigDecimal getTotalScore() { return totalScore; }
    public int getGamesPlayed() { return gamesPlayed; }
    public PlayerStatus getStatus() { return status; }
    public int getStatusRounds() { return statusRounds; }
    public int getAvatarSeed() { return avatarSeed; }
    public PlayerAttributes getAttributes() { return attributes; }
    public Long getVersion() { return version; }
}
