package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "ranking_history")
public class RankingHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "round_id")
    Long roundId;
    @Column(name = "fantasy_team_id")
    Long teamId;
    int position;
    @Column(name = "round_points")
    BigDecimal roundPoints;
    @Column(name = "total_points")
    BigDecimal totalPoints;
    BigDecimal patrimony;
    @Column(name = "created_at")
    Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
