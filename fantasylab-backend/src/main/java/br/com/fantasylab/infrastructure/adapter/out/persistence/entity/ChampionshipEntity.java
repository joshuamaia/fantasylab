package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "championships")
public class ChampionshipEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    int season;
    @Column(name = "total_rounds")
    int totalRounds;
    @Column(name = "current_round")
    int currentRound;
    @Column(name = "market_open")
    boolean marketOpen;
    long seed;
    @Version
    Long version;
}
