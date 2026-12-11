package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;

import java.math.BigDecimal;
import java.util.Map;

/** A participant's fantasy team and its virtual wallet. */
public class FantasyTeam {

    private final Long id;
    private final Long userId;
    private String name;
    private BigDecimal balance;
    private BigDecimal totalPoints;
    private BigDecimal lastRoundPoints;
    private final Long version;

    public FantasyTeam(Long id, Long userId, String name, BigDecimal balance, BigDecimal totalPoints,
                       BigDecimal lastRoundPoints, Long version) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.balance = Money.scale(balance);
        this.totalPoints = Money.scale(totalPoints);
        this.lastRoundPoints = Money.scale(lastRoundPoints);
        this.version = version;
    }

    public static FantasyTeam create(Long userId, String name) {
        return new FantasyTeam(null, userId, name, Money.INITIAL_BUDGET, Money.ZERO, Money.ZERO, null);
    }

    public void debit(BigDecimal amount) {
        if (amount.compareTo(balance) > 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient balance: required FC$ " + amount + ", available FC$ " + balance,
                    Map.of("required", amount, "available", balance));
        }
        balance = Money.scale(balance.subtract(amount));
    }

    public void credit(BigDecimal amount) {
        balance = Money.scale(balance.add(amount));
    }

    public void registerRoundPoints(BigDecimal roundPoints) {
        lastRoundPoints = Money.scale(roundPoints);
        totalPoints = Money.scale(totalPoints.add(roundPoints));
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public BigDecimal getBalance() { return balance; }
    public BigDecimal getTotalPoints() { return totalPoints; }
    public BigDecimal getLastRoundPoints() { return lastRoundPoints; }
    public Long getVersion() { return version; }
}
