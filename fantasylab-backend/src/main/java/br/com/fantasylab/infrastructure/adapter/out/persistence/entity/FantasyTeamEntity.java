package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "fantasy_teams")
public class FantasyTeamEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "user_id")
    Long userId;
    String name;
    BigDecimal balance;
    @Column(name = "total_points")
    BigDecimal totalPoints;
    @Column(name = "last_round_points")
    BigDecimal lastRoundPoints;
    @Version
    Long version;
}
