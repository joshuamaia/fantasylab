package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.Position;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "lineup_players")
public class LineupPlayerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "lineup_id")
    LineupEntity lineup;
    @Column(name = "player_id")
    Long playerId;
    @Enumerated(EnumType.STRING)
    Position position;
    @Column(name = "purchase_price")
    BigDecimal purchasePrice;
    @Column(name = "created_at")
    Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
