package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "market_transactions")
public class MarketTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "fantasy_team_id")
    Long teamId;
    @Column(name = "player_id")
    Long playerId;
    @Column(name = "round_number")
    Integer roundNumber;
    @Enumerated(EnumType.STRING)
    TransactionType type;
    BigDecimal price;
    @Column(name = "balance_after")
    BigDecimal balanceAfter;
    @Column(name = "created_at")
    Instant createdAt;
}
